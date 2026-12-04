package br.pucminas.aluguelcarros.seguranca;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import br.pucminas.aluguelcarros.exception.MuitasTentativasException;

/**
 * Limite de tentativas de login: 5 falhas em 15 minutos bloqueiam por 15 minutos, contadas por conta
 * (CPF + slug, ou e-mail) e por IP. Login certo zera o contador da conta.
 *
 * O bloqueio começa na 5ª falha e acaba 15 minutos depois. Tentar de novo durante o bloqueio não
 * aumenta o prazo: quem erra de propósito a senha de outra pessoa não a trava para sempre.
 *
 * Os contadores ficam em memória, numa instância só (basta por enquanto; com mais de uma instância
 * cada uma contaria separado).
 */
@Component
public class LimiteDeTentativas {

    static final int MAXIMO_DE_FALHAS = 5;
    static final Duration JANELA = Duration.ofMinutes(15);

    // Quantas falhas desde a primeira da janela e até quando a chave está bloqueada (null = não está)
    private record Contagem(int falhas, Instant inicio, Instant bloqueadaAte) {
    }

    // Acima disso, cada falha registrada também limpa as entradas vencidas (evita crescer sem fim)
    private static final int LIMPAR_ACIMA_DE = 10_000;

    private final Clock relogio;
    private final Map<String, Contagem> contagens = new ConcurrentHashMap<>();

    public LimiteDeTentativas(Clock relogio) {
        this.relogio = relogio;
    }

    public static String contaDeCliente(String slug, String cpf) {
        return "cliente:" + slug + ":" + cpf;
    }

    public static String contaDaEquipe(String emailMinusculo) {
        return "equipe:" + emailMinusculo;
    }

    /** Lança 429 se a conta ou o IP estiver bloqueado. Chamado antes de conferir a senha. */
    public void conferir(String conta, String ip) {
        Instant agora = relogio.instant();
        if (bloqueada(chaveDeConta(conta), agora) || bloqueada(chaveDeIp(ip), agora)) {
            throw new MuitasTentativasException();
        }
    }

    public void registrarFalha(String conta, String ip) {
        Instant agora = relogio.instant();
        somarFalha(chaveDeConta(conta), agora);
        somarFalha(chaveDeIp(ip), agora);
        if (contagens.size() > LIMPAR_ACIMA_DE) {
            contagens.values().removeIf(c -> vencida(c, agora));
        }
    }

    /** Login certo: a conta volta a ter 5 tentativas (o contador do IP continua). */
    public void registrarSucesso(String conta) {
        contagens.remove(chaveDeConta(conta));
    }

    // Só para os testes, que compartilham a mesma instância
    void limpar() {
        contagens.clear();
    }

    private boolean bloqueada(String chave, Instant agora) {
        Contagem c = contagens.get(chave);
        return c != null && c.bloqueadaAte() != null && agora.isBefore(c.bloqueadaAte());
    }

    private void somarFalha(String chave, Instant agora) {
        contagens.compute(chave, (k, atual) -> {
            if (atual == null || vencida(atual, agora)) {
                atual = new Contagem(0, agora, null);
            }
            if (atual.bloqueadaAte() != null) {
                return atual; // já bloqueada: não estende o prazo
            }
            int falhas = atual.falhas() + 1;
            Instant bloqueadaAte = falhas >= MAXIMO_DE_FALHAS ? agora.plus(JANELA) : null;
            return new Contagem(falhas, atual.inicio(), bloqueadaAte);
        });
    }

    // Vencida: o bloqueio acabou, ou (sem bloqueio) a primeira falha já saiu da janela de 15 minutos
    private static boolean vencida(Contagem c, Instant agora) {
        if (c.bloqueadaAte() != null) {
            return !agora.isBefore(c.bloqueadaAte());
        }
        return !agora.isBefore(c.inicio().plus(JANELA));
    }

    private static String chaveDeConta(String conta) {
        return "conta:" + conta;
    }

    private static String chaveDeIp(String ip) {
        return "ip:" + ip;
    }
}

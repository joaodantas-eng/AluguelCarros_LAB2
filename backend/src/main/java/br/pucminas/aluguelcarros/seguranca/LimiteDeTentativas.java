package br.pucminas.aluguelcarros.seguranca;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.stereotype.Component;

import br.pucminas.aluguelcarros.exception.MuitasTentativasException;

/**
 * Limite de tentativas de login: em 15 minutos, 5 falhas na mesma conta (CPF + slug, ou e-mail) ou 20
 * vindas do mesmo IP bloqueiam por 15 minutos. O limite do IP é maior porque um IP pode ser de muita
 * gente (o Wi-Fi do balcão, a internet do celular com IP compartilhado). Login certo zera o contador da conta.
 *
 * Cada tentativa é reservada ANTES de conferir a senha, numa operação atômica (compute) que soma e
 * confere o limite de uma vez: uma rajada de requisições em paralelo não passa inteira antes de o
 * bloqueio começar. A reserva já conta como falha; o login certo a devolve.
 *
 * O bloqueio começa na tentativa reservada que atinge o limite e acaba 15 minutos depois. Tentar de novo durante o
 * bloqueio não aumenta o prazo: quem erra de propósito a senha de outra pessoa não a trava para sempre.
 *
 * Os contadores ficam em memória, numa instância só (basta por enquanto; com mais de uma instância
 * cada uma contaria separado).
 */
@Component
public class LimiteDeTentativas {

    static final int MAXIMO_POR_CONTA = 5;
    static final int MAXIMO_POR_IP = 20;
    static final Duration JANELA = Duration.ofMinutes(15);

    static final int MAXIMO_CADASTROS_POR_IP = 5;
    static final Duration JANELA_DE_CADASTRO = Duration.ofHours(1);
    static final String MENSAGEM_DE_CADASTRO =
            "Muitos cadastros feitos daqui em pouco tempo. Tente de novo daqui a uma hora.";

    // Tentativas contadas desde a primeira da janela, o limite da chave e até quando ela está bloqueada (null = não está)
    private record Contagem(int falhas, int maximo, Instant inicio, Instant bloqueadaAte) {
    }

    // As entradas vencidas saem do mapa no máximo uma vez por minuto
    private static final Duration INTERVALO_DE_LIMPEZA = Duration.ofMinutes(1);

    private final Clock relogio;
    private final Map<String, Contagem> contagens = new ConcurrentHashMap<>();
    private final AtomicReference<Instant> proximaLimpeza;
    // Cadastros de cliente por IP: os instantes dos últimos cadastros (janela deslizante de 1 hora)
    private final Map<String, Deque<Instant>> cadastrosPorIp = new ConcurrentHashMap<>();

    public LimiteDeTentativas(Clock relogio) {
        this.relogio = relogio;
        this.proximaLimpeza = new AtomicReference<>(relogio.instant().plus(INTERVALO_DE_LIMPEZA));
    }

    public static String contaDeCliente(String slug, String cpf) {
        return "cliente:" + slug + ":" + cpf;
    }

    public static String contaDaEquipe(String emailMinusculo) {
        return "equipe:" + emailMinusculo;
    }

    public static String contaDaPlataforma(String emailMinusculo) {
        return "plataforma:" + emailMinusculo;
    }

    // A troca da própria senha na Minha conta: a senha atual também não pode ser tentada sem trava
    public static String contaDaTrocaDeSenha(Long usuarioId) {
        return "troca-senha:" + usuarioId;
    }

    /**
     * Reserva uma tentativa para a conta e para o IP, antes de conferir a senha. Lança 429 se um dos
     * dois já está bloqueado. A reserva conta como falha até o login dar certo (registrarSucesso).
     */
    public void reservar(String conta, String ip) {
        Instant agora = relogio.instant();
        limparVencidas(agora);
        String chaveDaConta = chaveDeConta(conta);
        if (!somar(chaveDaConta, MAXIMO_POR_CONTA, agora)) {
            throw new MuitasTentativasException();
        }
        if (!somar(chaveDeIp(ip), MAXIMO_POR_IP, agora)) {
            devolver(chaveDaConta);
            throw new MuitasTentativasException();
        }
    }

    /** Login certo: a conta volta a ter 5 tentativas e a reserva do IP é devolvida. */
    public void registrarSucesso(String conta, String ip) {
        contagens.remove(chaveDeConta(conta));
        devolver(chaveDeIp(ip));
    }

    /**
     * Reserva um cadastro de cliente para o IP: no máximo 5 em qualquer intervalo de 1 hora (janela deslizante:
     * o cadastro mais antigo sai da conta uma hora depois dele). Lança 429 se já são 5. Só o que passou das
     * conferências do cadastro chega aqui, então um CPF digitado errado não gasta o limite.
     */
    public void reservarCadastro(String ip) {
        Instant agora = relogio.instant();
        limparVencidas(agora);
        boolean[] aceito = { false };
        cadastrosPorIp.compute(ip, (k, recentes) -> {
            Deque<Instant> fila = recentes == null ? new ArrayDeque<>() : recentes;
            while (!fila.isEmpty() && !agora.isBefore(fila.peekFirst().plus(JANELA_DE_CADASTRO))) {
                fila.pollFirst();
            }
            if (fila.size() < MAXIMO_CADASTROS_POR_IP) {
                fila.addLast(agora);
                aceito[0] = true;
            }
            return fila;
        });
        if (!aceito[0]) {
            throw new MuitasTentativasException(MENSAGEM_DE_CADASTRO);
        }
    }

    // Só para os testes (de outros pacotes também), que compartilham a mesma instância
    public void limpar() {
        contagens.clear();
        cadastrosPorIp.clear();
    }

    // Soma uma tentativa de forma atômica; devolve false (sem somar) se a chave está bloqueada
    private boolean somar(String chave, int maximo, Instant agora) {
        boolean[] aceita = { false };
        contagens.compute(chave, (k, atual) -> {
            if (atual == null || vencida(atual, agora)) {
                atual = new Contagem(0, maximo, agora, null);
            }
            if (atual.bloqueadaAte() != null) {
                return atual; // já bloqueada: recusa e não estende o prazo
            }
            aceita[0] = true;
            int falhas = atual.falhas() + 1;
            Instant bloqueadaAte = falhas >= atual.maximo() ? agora.plus(JANELA) : null;
            return new Contagem(falhas, atual.maximo(), atual.inicio(), bloqueadaAte);
        });
        return aceita[0];
    }

    // Desfaz uma reserva (login certo ou IP recusado); se a contagem cai abaixo do limite, desbloqueia
    private void devolver(String chave) {
        contagens.computeIfPresent(chave, (k, atual) -> {
            int falhas = atual.falhas() - 1;
            if (falhas <= 0) {
                return null;
            }
            return new Contagem(falhas, atual.maximo(), atual.inicio(),
                    falhas >= atual.maximo() ? atual.bloqueadaAte() : null);
        });
    }

    private void limparVencidas(Instant agora) {
        Instant prevista = proximaLimpeza.get();
        if (agora.isBefore(prevista) || !proximaLimpeza.compareAndSet(prevista, agora.plus(INTERVALO_DE_LIMPEZA))) {
            return;
        }
        contagens.values().removeIf(c -> vencida(c, agora));
        // Por chave, dentro do compute: a fila só é lida e alterada sob a trava da chave
        for (String ip : cadastrosPorIp.keySet()) {
            cadastrosPorIp.computeIfPresent(ip, (k, fila) -> {
                while (!fila.isEmpty() && !agora.isBefore(fila.peekFirst().plus(JANELA_DE_CADASTRO))) {
                    fila.pollFirst();
                }
                return fila.isEmpty() ? null : fila;
            });
        }
    }

    // Vencida: o bloqueio acabou, ou (sem bloqueio) a primeira tentativa já saiu da janela de 15 minutos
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

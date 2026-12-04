package br.pucminas.aluguelcarros.regras;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

// Regras puras de diárias, valores e disponibilidade (sem banco de dados).
public final class RegrasAluguel {

    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM", Locale.forLanguageTag("pt-BR"));

    private RegrasAluguel() {
    }

    // Cada 24h começada conta como uma diária.
    public static int quantidadeDiarias(LocalDateTime retirada, LocalDateTime devolucao) {
        if (!devolucao.isAfter(retirada)) {
            throw new RegraNegocioException("A devolução precisa ser depois da retirada");
        }
        Duration duracao = Duration.between(retirada, devolucao);
        long dias = duracao.toDays();
        boolean sobra = !duracao.equals(Duration.ofDays(dias));
        return (int) (sobra ? dias + 1 : dias);
    }

    public static BigDecimal valorTotal(BigDecimal valorDiaria, int diarias) {
        return valorDiaria.multiply(BigDecimal.valueOf(diarias)).setScale(2, RoundingMode.HALF_UP);
    }

    // Só vale para pedidos que ocupam o carro (EM_ANALISE, APROVADO, RETIRADO, DEVOLVIDO).
    public static Ocupacao ocupacaoDe(PedidoAluguel p, int intervaloDias) {
        LocalDate livre = switch (p.getStatus()) {
            case EM_ANALISE, APROVADO -> p.getDevolucao().toLocalDate().plusDays(intervaloDias);
            case RETIRADO -> null;
            case DEVOLVIDO -> p.getDevolucaoReal().toLocalDate().plusDays(intervaloDias);
            case REPROVADO, CANCELADO ->
                    throw new IllegalArgumentException("Pedido " + p.getStatus() + " não ocupa o carro");
        };
        return new Ocupacao(p.getId(), p.getRetirada(), livre);
    }

    // Bloqueio por datas como ocupação, sem pedido e sem intervalo depois (o bloqueio já é o tempo de preparo).
    // A ocupação conta em dias: um fim no meio do dia segura o dia inteiro; à meia-noite, libera o próprio dia.
    public static Ocupacao ocupacaoDoBloqueio(LocalDateTime inicio, LocalDateTime fim) {
        LocalDate diaDoFim = fim.toLocalDate();
        LocalDate livre = fim.equals(diaDoFim.atStartOfDay()) ? diaDoFim : diaDoFim.plusDays(1);
        return new Ocupacao(null, inicio, livre);
    }

    // O bloqueio [inicio, fim) cruza o aluguel do pedido? Carro retirado fica fora até ser devolvido.
    // Só vale para pedidos ativos (EM_ANALISE, APROVADO, RETIRADO).
    public static boolean bloqueioCobre(LocalDateTime inicio, LocalDateTime fim, PedidoAluguel p) {
        boolean semFim = p.getStatus() == StatusPedido.RETIRADO;
        return fim.isAfter(p.getRetirada()) && (semFim || inicio.isBefore(p.getDevolucao()));
    }

    // Vazio se o período está livre; senão, a maior data em que o carro volta a ficar livre
    // entre as ocupações que conflitam (LocalDate.MAX se alguma não tem fim).
    public static Optional<LocalDate> conflito(LocalDateTime retirada, LocalDateTime devolucao,
                                               List<Ocupacao> ocupacoes, Long ignorarPedidoId) {
        LocalDate maior = null;
        for (Ocupacao o : ocupacoes) {
            if (ignorarPedidoId != null && ignorarPedidoId.equals(o.pedidoId())) {
                continue;
            }
            boolean semFim = o.livreAPartirDe() == null;
            boolean retiradaAntesDoFim = semFim || retirada.isBefore(o.livreAPartirDe().atStartOfDay());
            if (retiradaAntesDoFim && devolucao.isAfter(o.inicio())) {
                LocalDate livre = semFim ? LocalDate.MAX : o.livreAPartirDe();
                if (maior == null || livre.isAfter(maior)) {
                    maior = livre;
                }
            }
        }
        return Optional.ofNullable(maior);
    }

    public static void validarRetiradaFutura(LocalDateTime retirada, Clock clock) {
        if (retirada.isBefore(LocalDateTime.now(clock))) {
            throw new RegraNegocioException("A retirada não pode ser no passado");
        }
    }

    public static String mensagemOcupado(LocalDate livre) {
        String base = "Este carro não está livre nessas datas. ";
        if (LocalDate.MAX.equals(livre)) {
            return base + "Ele ainda não foi devolvido.";
        }
        return base + "Livre a partir de " + DIA_MES.format(livre) + ".";
    }
}

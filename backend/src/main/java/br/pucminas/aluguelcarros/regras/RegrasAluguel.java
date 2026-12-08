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

    // A partir de quantas diárias vale cada desconto por período
    public static final int DIARIAS_DESCONTO_SEMANA = 7;
    public static final int DIARIAS_DESCONTO_MES = 30;

    /** O preço sem adicionais (vitrine): o mesmo cálculo de baixo com a lista vazia. */
    public static Preco valorTotal(BigDecimal valorDiaria, int diarias, Integer descontoSemanaPct,
            Integer descontoMesPct) {
        return valorTotal(valorDiaria, diarias, descontoSemanaPct, descontoMesPct, List.of());
    }

    /**
     * O único cálculo do preço (vitrine e pedido). Desconto da semana a partir de 7 diárias, do mês a partir
     * de 30; vale o maior aplicável e a faixa devolvida é a que deu esse desconto (no empate, a de 30).
     * Nulo ou zero = sem desconto (e sem faixa). Os adicionais entram depois do desconto, que não vale para eles:
     * total = subtotal − desconto + adicionais. Dinheiro com 2 casas, HALF_UP.
     */
    public static Preco valorTotal(BigDecimal valorDiaria, int diarias, Integer descontoSemanaPct,
            Integer descontoMesPct, List<ItemAdicional> adicionais) {
        BigDecimal subtotal = valorDiaria.multiply(BigDecimal.valueOf(diarias)).setScale(2, RoundingMode.HALF_UP);
        int semana = diarias >= DIARIAS_DESCONTO_SEMANA && descontoSemanaPct != null ? descontoSemanaPct : 0;
        int mes = diarias >= DIARIAS_DESCONTO_MES && descontoMesPct != null ? descontoMesPct : 0;
        int pct = 0;
        Integer faixa = null;
        if (mes > 0 && mes >= semana) {
            pct = mes;
            faixa = DIARIAS_DESCONTO_MES;
        } else if (semana > 0) {
            pct = semana;
            faixa = DIARIAS_DESCONTO_SEMANA;
        }
        BigDecimal desconto = subtotal.multiply(BigDecimal.valueOf(pct))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal valorAdicionais = BigDecimal.ZERO.setScale(2);
        for (ItemAdicional item : adicionais) {
            valorAdicionais = valorAdicionais.add(valorDoAdicional(item, diarias));
        }
        return new Preco(subtotal, pct, desconto, subtotal.subtract(desconto).add(valorAdicionais), faixa,
                valorAdicionais);
    }

    /** Quanto um adicional custa no aluguel: valor × diárias (POR_DIA) ou o valor uma vez (POR_ALUGUEL). */
    public static BigDecimal valorDoAdicional(ItemAdicional item, int diarias) {
        BigDecimal vezes = switch (item.cobranca()) {
            case POR_DIA -> BigDecimal.valueOf(diarias);
            case POR_ALUGUEL -> BigDecimal.ONE;
        };
        return item.valor().multiply(vezes).setScale(2, RoundingMode.HALF_UP);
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

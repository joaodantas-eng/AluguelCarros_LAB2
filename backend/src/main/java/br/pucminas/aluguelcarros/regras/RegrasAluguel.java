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

    // Limites contra abuso e contra valores que o banco não guarda
    public static final int MAXIMO_DE_DIARIAS = 90;
    public static final int ANTECEDENCIA_MAXIMA_DIAS = 365;
    // O maior valor que cabe nas colunas de dinheiro (10 dígitos, 2 casas)
    public static final BigDecimal VALOR_MAXIMO = new BigDecimal("99999999.99");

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
        long diarias = sobra ? dias + 1 : dias;
        if (diarias > MAXIMO_DE_DIARIAS) {
            throw new RegraNegocioException("O aluguel pode ter no máximo " + MAXIMO_DE_DIARIAS
                    + " diárias. Para períodos maiores, fale com a locadora.");
        }
        return (int) diarias;
    }

    /** Valor acima do que o banco guarda (R$ 99.999.999,99) vira 400, não 500. */
    public static void conferirLimiteDeValor(BigDecimal... valores) {
        for (BigDecimal valor : valores) {
            if (valor != null && valor.compareTo(VALOR_MAXIMO) > 0) {
                throw new RegraNegocioException(
                        "O valor passou do limite que o sistema aceita. Confira as datas e os valores.");
            }
        }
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
        LocalDateTime agora = LocalDateTime.now(clock);
        if (retirada.isBefore(agora)) {
            throw new RegraNegocioException("A retirada não pode ser no passado");
        }
        if (retirada.isAfter(agora.plusDays(ANTECEDENCIA_MAXIMA_DIAS))) {
            throw new RegraNegocioException("A retirada pode ser marcada até 1 ano à frente.");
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

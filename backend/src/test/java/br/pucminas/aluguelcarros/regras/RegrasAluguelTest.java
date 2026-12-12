package br.pucminas.aluguelcarros.regras;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.CobrancaAdicional;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegrasAluguelTest {

    private static LocalDateTime dh(int dia, int hora, int min) {
        return LocalDateTime.of(2026, 12, dia, hora, min);
    }

    private static PedidoAluguel pedido(Long id, StatusPedido status, LocalDateTime retirada,
                                        LocalDateTime devolucao, LocalDateTime devolucaoReal) {
        PedidoAluguel p = new PedidoAluguel();
        p.setId(id);
        p.setStatus(status);
        p.setRetirada(retirada);
        p.setDevolucao(devolucao);
        p.setDevolucaoReal(devolucaoReal);
        return p;
    }

    @Test
    void diariasArredondaParaCima() {
        assertThat(RegrasAluguel.quantidadeDiarias(dh(12, 9, 0), dh(14, 9, 0))).isEqualTo(2);
        assertThat(RegrasAluguel.quantidadeDiarias(dh(12, 9, 0), dh(14, 9, 1))).isEqualTo(3);
        assertThat(RegrasAluguel.quantidadeDiarias(dh(12, 9, 0), dh(12, 9, 1))).isEqualTo(1);
    }

    @Test
    void devolucaoIgualRetiradaRecusa() {
        assertThatThrownBy(() -> RegrasAluguel.quantidadeDiarias(dh(12, 9, 0), dh(12, 9, 0)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("A devolução precisa ser depois da retirada");
    }

    @Test
    void totalComDuasCasas() {
        Preco p = RegrasAluguel.valorTotal(new BigDecimal("219.00"), 2, null, null);
        assertThat(p.subtotal()).isEqualByComparingTo("438.00");
        assertThat(p.total()).isEqualByComparingTo("438.00");
        assertThat(p.total().scale()).isEqualTo(2);
        assertThat(p.descontoPct()).isZero();
        assertThat(p.valorDesconto()).isEqualByComparingTo("0.00");
        assertThat(p.valorDesconto().scale()).isEqualTo(2);
    }

    // ===================== DESCONTO POR PERÍODO =====================

    @Test
    void seisDiariasNaoTemDesconto() {
        Preco p = RegrasAluguel.valorTotal(new BigDecimal("129.00"), 6, 10, 20);
        assertThat(p.subtotal()).isEqualByComparingTo("774.00");
        assertThat(p.descontoPct()).isZero();
        assertThat(p.valorDesconto()).isEqualByComparingTo("0.00");
        assertThat(p.total()).isEqualByComparingTo("774.00");
    }

    // O exemplo da decisão: "Desconto de 10% (7 diárias ou mais): −R$ 90,30"
    @Test
    void seteDiariasTemODescontoDaSemana() {
        Preco p = RegrasAluguel.valorTotal(new BigDecimal("129.00"), 7, 10, 20);
        assertThat(p.subtotal()).isEqualByComparingTo("903.00");
        assertThat(p.descontoPct()).isEqualTo(10);
        assertThat(p.valorDesconto()).isEqualByComparingTo("90.30");
        assertThat(p.total()).isEqualByComparingTo("812.70");
        assertThat(p.total().scale()).isEqualTo(2);
    }

    @Test
    void trintaDiariasTemOMaiorDesconto() {
        Preco mes = RegrasAluguel.valorTotal(new BigDecimal("100.00"), 30, 10, 20);
        assertThat(mes.descontoPct()).isEqualTo(20);
        assertThat(mes.valorDesconto()).isEqualByComparingTo("600.00");
        assertThat(mes.total()).isEqualByComparingTo("2400.00");
        // Vale o maior aplicável, mesmo que seja o da semana
        Preco semana = RegrasAluguel.valorTotal(new BigDecimal("100.00"), 30, 25, 20);
        assertThat(semana.descontoPct()).isEqualTo(25);
        assertThat(semana.total()).isEqualByComparingTo("2250.00");
        // 29 diárias ainda não pegam o do mês
        assertThat(RegrasAluguel.valorTotal(new BigDecimal("100.00"), 29, 10, 20).descontoPct()).isEqualTo(10);
        // Só o do mês configurado: de 7 a 29 diárias não há desconto
        assertThat(RegrasAluguel.valorTotal(new BigDecimal("100.00"), 7, null, 20).descontoPct()).isZero();
        assertThat(RegrasAluguel.valorTotal(new BigDecimal("100.00"), 30, null, 20).descontoPct()).isEqualTo(20);
    }

    @Test
    void descontoArredondaParaCimaNaMetade() {
        // 7 × 100,35 = 702,45; 10% = 70,245 -> 70,25 (HALF_UP; HALF_EVEN daria 70,24)
        Preco p = RegrasAluguel.valorTotal(new BigDecimal("100.35"), 7, 10, null);
        assertThat(p.valorDesconto()).isEqualByComparingTo("70.25");
        assertThat(p.valorDesconto().scale()).isEqualTo(2);
        assertThat(p.total()).isEqualByComparingTo("632.20");
        assertThat(p.subtotal().add(p.valorDesconto().negate())).isEqualByComparingTo(p.total());
    }

    // A faixa citada na frase é a que deu o desconto, não a que as diárias alcançam
    @Test
    void faixaEAQueDeuODesconto() {
        BigDecimal diaria = new BigDecimal("100.00");
        assertThat(RegrasAluguel.valorTotal(diaria, 6, 10, 20).faixaDescontoDias()).isNull();
        assertThat(RegrasAluguel.valorTotal(diaria, 7, 10, 20).faixaDescontoDias()).isEqualTo(7);
        // Caso normal de 30+ diárias: 30
        assertThat(RegrasAluguel.valorTotal(diaria, 30, 10, 20).faixaDescontoDias()).isEqualTo(30);
        // Só o desconto da semana, 30+ diárias: 7
        Preco soSemana = RegrasAluguel.valorTotal(diaria, 30, 10, null);
        assertThat(soSemana.descontoPct()).isEqualTo(10);
        assertThat(soSemana.faixaDescontoDias()).isEqualTo(7);
        // A semana dá mais que o mês, 30+ diárias: 7
        Preco semanaMaior = RegrasAluguel.valorTotal(diaria, 30, 25, 20);
        assertThat(semanaMaior.descontoPct()).isEqualTo(25);
        assertThat(semanaMaior.faixaDescontoDias()).isEqualTo(7);
        // Empate: cita 30
        assertThat(RegrasAluguel.valorTotal(diaria, 30, 15, 15).faixaDescontoDias()).isEqualTo(30);
        // Sem desconto: sem faixa
        assertThat(RegrasAluguel.valorTotal(diaria, 40, null, 0).faixaDescontoDias()).isNull();
    }

    @Test
    void descontoNuloOuZeroNaoMudaOTotal() {
        Preco nulo = RegrasAluguel.valorTotal(new BigDecimal("129.00"), 40, null, null);
        Preco zero = RegrasAluguel.valorTotal(new BigDecimal("129.00"), 40, 0, 0);
        assertThat(nulo.descontoPct()).isZero();
        assertThat(zero.descontoPct()).isZero();
        assertThat(nulo.total()).isEqualByComparingTo("5160.00");
        assertThat(zero.total()).isEqualByComparingTo("5160.00");
    }

    // Adicionais: POR_DIA = valor × diárias, POR_ALUGUEL = valor uma vez; o desconto não incide sobre eles
    @Test
    void adicionalPorDiaEPorAluguelSemDesconto() {
        List<ItemAdicional> itens = List.of(new ItemAdicional(new BigDecimal("15.00"), CobrancaAdicional.POR_DIA),
                new ItemAdicional(new BigDecimal("50.00"), CobrancaAdicional.POR_ALUGUEL));
        Preco p = RegrasAluguel.valorTotal(new BigDecimal("219.00"), 5, null, null, itens);
        assertThat(p.subtotal()).isEqualByComparingTo("1095.00");
        assertThat(p.valorDesconto()).isEqualByComparingTo("0.00");
        assertThat(p.valorAdicionais()).isEqualByComparingTo("125.00");
        assertThat(p.valorAdicionais().scale()).isEqualTo(2);
        assertThat(p.total()).isEqualByComparingTo("1220.00");
    }

    @Test
    void descontoNaoIncideSobreOsAdicionais() {
        List<ItemAdicional> itens = List.of(new ItemAdicional(new BigDecimal("15.00"), CobrancaAdicional.POR_DIA),
                new ItemAdicional(new BigDecimal("50.00"), CobrancaAdicional.POR_ALUGUEL));
        // 7 × 129 = 903; 10% = 90,30; adicionais 7 × 15 + 50 = 155; total 903 − 90,30 + 155 = 967,70
        Preco p = RegrasAluguel.valorTotal(new BigDecimal("129.00"), 7, 10, 20, itens);
        assertThat(p.subtotal()).isEqualByComparingTo("903.00");
        assertThat(p.descontoPct()).isEqualTo(10);
        assertThat(p.valorDesconto()).isEqualByComparingTo("90.30");
        assertThat(p.valorAdicionais()).isEqualByComparingTo("155.00");
        assertThat(p.total()).isEqualByComparingTo("967.70");
        assertThat(p.faixaDescontoDias()).isEqualTo(7);
    }

    @Test
    void semAdicionaisOValorDosAdicionaisEZero() {
        Preco p = RegrasAluguel.valorTotal(new BigDecimal("219.00"), 2, null, null);
        assertThat(p.valorAdicionais()).isEqualByComparingTo("0.00");
        assertThat(p.valorAdicionais().scale()).isEqualTo(2);
        assertThat(p.total()).isEqualByComparingTo("438.00");
        assertThat(RegrasAluguel.valorTotal(new BigDecimal("219.00"), 2, null, null, List.of()).total())
            .isEqualByComparingTo("438.00");
    }

    @Test
    void valorDoAdicionalArredondaEmDuasCasas() {
        assertThat(RegrasAluguel.valorDoAdicional(new ItemAdicional(new BigDecimal("0.01"), CobrancaAdicional.POR_DIA), 3))
            .isEqualByComparingTo("0.03");
        assertThat(RegrasAluguel.valorDoAdicional(
                new ItemAdicional(new BigDecimal("9999.99"), CobrancaAdicional.POR_ALUGUEL), 30))
            .isEqualByComparingTo("9999.99");
    }

    @Test
    void intervaloContaEmDiasDeCalendario() {
        PedidoAluguel p = pedido(1L, StatusPedido.APROVADO, dh(14, 9, 0), dh(15, 18, 0), null);
        Ocupacao o = RegrasAluguel.ocupacaoDe(p, 2);
        assertThat(o.livreAPartirDe()).isEqualTo(LocalDate.of(2026, 12, 17));

        assertThat(RegrasAluguel.conflito(dh(16, 23, 59), dh(20, 9, 0), List.of(o), null))
                .contains(LocalDate.of(2026, 12, 17));
        assertThat(RegrasAluguel.conflito(dh(17, 0, 0), dh(20, 9, 0), List.of(o), null)).isEmpty();
    }

    @Test
    void retiradoNaoTemFim() {
        PedidoAluguel p = pedido(1L, StatusPedido.RETIRADO, dh(8, 9, 0), dh(10, 9, 0), null);
        Ocupacao o = RegrasAluguel.ocupacaoDe(p, 1);
        assertThat(o.livreAPartirDe()).isNull();
        assertThat(RegrasAluguel.conflito(dh(20, 9, 0), dh(22, 9, 0), List.of(o), null))
                .contains(LocalDate.MAX);
    }

    @Test
    void devolvidoUsaDataReal() {
        PedidoAluguel p = pedido(1L, StatusPedido.DEVOLVIDO, dh(10, 9, 0), dh(20, 9, 0), dh(12, 10, 0));
        Ocupacao o = RegrasAluguel.ocupacaoDe(p, 1);
        assertThat(o.livreAPartirDe()).isEqualTo(LocalDate.of(2026, 12, 13));
        assertThat(RegrasAluguel.conflito(dh(13, 0, 0), dh(15, 0, 0), List.of(o), null)).isEmpty();
    }

    @Test
    void ignoraOProprioPedido() {
        Ocupacao o = new Ocupacao(7L, dh(14, 9, 0), LocalDate.of(2026, 12, 17));
        assertThat(RegrasAluguel.conflito(dh(15, 9, 0), dh(16, 9, 0), List.of(o), 7L)).isEmpty();
        assertThat(RegrasAluguel.conflito(dh(15, 9, 0), dh(16, 9, 0), List.of(o), 8L)).isPresent();
    }

    @Test
    void pedidoAntesDaOcupacaoNaoConflita() {
        Ocupacao o = new Ocupacao(1L, dh(20, 9, 0), LocalDate.of(2026, 12, 23));
        assertThat(RegrasAluguel.conflito(dh(10, 9, 0), dh(20, 8, 0), List.of(o), null)).isEmpty();
        assertThat(RegrasAluguel.conflito(dh(10, 9, 0), dh(20, 9, 1), List.of(o), null))
                .isEqualTo(Optional.of(LocalDate.of(2026, 12, 23)));
    }

    @Test
    void retornaMaiorDataLivreEntreConflitos() {
        Ocupacao a = new Ocupacao(1L, dh(14, 9, 0), LocalDate.of(2026, 12, 17));
        Ocupacao b = new Ocupacao(2L, dh(18, 9, 0), LocalDate.of(2026, 12, 22));
        assertThat(RegrasAluguel.conflito(dh(15, 9, 0), dh(19, 9, 0), List.of(a, b), null))
                .contains(LocalDate.of(2026, 12, 22));
    }

    @Test
    void reprovadoOuCanceladoNaoOcupa() {
        PedidoAluguel p = pedido(1L, StatusPedido.CANCELADO, dh(14, 9, 0), dh(15, 9, 0), null);
        assertThatThrownBy(() -> RegrasAluguel.ocupacaoDe(p, 1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void retiradaNoPassadoRecusa() {
        Clock clock = Clock.fixed(
                LocalDateTime.of(2026, 12, 1, 12, 0).atZone(ZoneId.of("America/Sao_Paulo")).toInstant(),
                ZoneId.of("America/Sao_Paulo"));
        assertThatThrownBy(() -> RegrasAluguel.validarRetiradaFutura(dh(1, 11, 59), clock))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("A retirada não pode ser no passado");
        RegrasAluguel.validarRetiradaFutura(dh(1, 12, 0), clock);
    }

    @Test
    void noventaDiariasPassamENoventaEUmaNao() {
        LocalDateTime retirada = dh(1, 9, 0);
        assertThat(RegrasAluguel.quantidadeDiarias(retirada, retirada.plusDays(90))).isEqualTo(90);
        assertThatThrownBy(() -> RegrasAluguel.quantidadeDiarias(retirada, retirada.plusDays(90).plusMinutes(1)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("O aluguel pode ter no máximo 90 diárias. Para períodos maiores, fale com a locadora.");
    }

    @Test
    void retiradaAteUmAnoAFrente() {
        Clock clock = Clock.fixed(
                LocalDateTime.of(2026, 12, 1, 12, 0).atZone(ZoneId.of("America/Sao_Paulo")).toInstant(),
                ZoneId.of("America/Sao_Paulo"));
        LocalDateTime agora = LocalDateTime.of(2026, 12, 1, 12, 0);
        RegrasAluguel.validarRetiradaFutura(agora.plusDays(365), clock);
        assertThatThrownBy(() -> RegrasAluguel.validarRetiradaFutura(agora.plusDays(366), clock))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("A retirada pode ser marcada até 1 ano à frente.");
    }

    @Test
    void valorAcimaDoLimiteDoBancoRecusa() {
        RegrasAluguel.conferirLimiteDeValor(new BigDecimal("99999999.99"));
        assertThatThrownBy(() -> RegrasAluguel.conferirLimiteDeValor(new BigDecimal("100000000.00")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("O valor passou do limite que o sistema aceita. Confira as datas e os valores.");
    }

    @Test
    void mensagemFormatada() {
        assertThat(RegrasAluguel.mensagemOcupado(LocalDate.of(2026, 12, 17)))
                .isEqualTo("Este carro não está livre nessas datas. Livre a partir de 17/12.");
        assertThat(RegrasAluguel.mensagemOcupado(LocalDate.MAX))
                .isEqualTo("Este carro não está livre nessas datas. Ele ainda não foi devolvido.");
    }

    // ---------- bloqueio por datas ----------

    @Test
    void bloqueioOcupaAteODiaDoFimSemIntervalo() {
        // Termina à meia-noite: livre no próprio dia do fim (sem intervalo depois do bloqueio)
        Ocupacao o = RegrasAluguel.ocupacaoDoBloqueio(dh(10, 0, 0), dh(13, 0, 0));
        assertThat(o.pedidoId()).isNull();
        assertThat(o.inicio()).isEqualTo(dh(10, 0, 0));
        assertThat(o.livreAPartirDe()).isEqualTo(LocalDate.of(2026, 12, 13));
        assertThat(RegrasAluguel.conflito(dh(12, 9, 0), dh(14, 9, 0), List.of(o), null))
                .contains(LocalDate.of(2026, 12, 13));
        assertThat(RegrasAluguel.conflito(dh(13, 0, 0), dh(14, 9, 0), List.of(o), null)).isEmpty();
    }

    @Test
    void bloqueioQueTerminaNoMeioDoDiaSeguraODiaInteiro() {
        Ocupacao o = RegrasAluguel.ocupacaoDoBloqueio(dh(10, 8, 0), dh(12, 18, 0));
        assertThat(o.livreAPartirDe()).isEqualTo(LocalDate.of(2026, 12, 13));
        assertThat(RegrasAluguel.conflito(dh(12, 9, 0), dh(12, 20, 0), List.of(o), null)).isPresent();
    }

    @Test
    void bloqueioCobreAluguelQuandoOsPeriodosSeCruzam() {
        PedidoAluguel p = pedido(1L, StatusPedido.APROVADO, dh(14, 9, 0), dh(16, 9, 0), null);
        assertThat(RegrasAluguel.bloqueioCobre(dh(15, 0, 0), dh(17, 0, 0), p)).isTrue();
        assertThat(RegrasAluguel.bloqueioCobre(dh(10, 0, 0), dh(14, 9, 0), p)).isFalse();
        assertThat(RegrasAluguel.bloqueioCobre(dh(16, 9, 0), dh(18, 0, 0), p)).isFalse();
    }

    @Test
    void carroRetiradoNaoDeixaBloquearDepoisDaRetirada() {
        PedidoAluguel p = pedido(1L, StatusPedido.RETIRADO, dh(14, 9, 0), dh(16, 9, 0), null);
        assertThat(RegrasAluguel.bloqueioCobre(dh(20, 0, 0), dh(22, 0, 0), p)).isTrue();
        assertThat(RegrasAluguel.bloqueioCobre(dh(10, 0, 0), dh(14, 9, 0), p)).isFalse();
    }
}

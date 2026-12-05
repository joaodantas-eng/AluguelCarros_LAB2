package br.pucminas.aluguelcarros.regras;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import br.pucminas.aluguelcarros.model.NivelCombustivel;
import br.pucminas.aluguelcarros.model.RegraCombustivel;

class ExtrasTest {

    private static final LocalDateTime PREVISTA = LocalDateTime.parse("2026-12-14T09:00");

    // Até 200 km por dia, R$ 0,80 por km; atraso R$ 25,00 por hora
    private static final RegrasDoAluguel COM_LIMITE = new RegrasDoAluguel(RegraCombustivel.MESMO_NIVEL, false, 200,
            new BigDecimal("0.80"), null, new BigDecimal("25.00"));

    private static final RegrasDoAluguel SEM_REGRAS = new RegrasDoAluguel(null, true, null, null, null, null);

    @Test
    void kmExcedenteDaDecisao() {
        // 2 diárias × 200 km = 400 km; rodou 520 km -> 120 km × R$ 0,80 = R$ 96,00
        Extras e = Extras.calcular(COM_LIMITE, 2, 10_000, 10_520, PREVISTA, PREVISTA);
        assertThat(e.kmExcedente()).isEqualTo(120);
        assertThat(e.valorKmExtra()).isEqualByComparingTo("96.00");
        assertThat(e.valorKmExtra().scale()).isEqualTo(2);
        assertThat(e.valorExtras()).isEqualByComparingTo("96.00");
    }

    @Test
    void dentroDoLimiteNaoCobraKm() {
        Extras e = Extras.calcular(COM_LIMITE, 2, 10_000, 10_400, PREVISTA, PREVISTA);
        assertThat(e.kmExcedente()).isZero();
        assertThat(e.valorKmExtra()).isEqualByComparingTo("0.00");
        assertThat(e.valorExtras()).isEqualByComparingTo("0.00");
    }

    @Test
    void semLimiteNaoCalculaKm() {
        RegrasDoAluguel livre = new RegrasDoAluguel(RegraCombustivel.MESMO_NIVEL, true, null, null, null, null);
        Extras e = Extras.calcular(livre, 2, 10_000, 15_000, PREVISTA, PREVISTA);
        assertThat(e.kmExcedente()).isNull();
        assertThat(e.valorKmExtra()).isNull();
        assertThat(e.valorExtras()).isEqualByComparingTo("0.00");
    }

    @Test
    void semKmNaoCalculaKm() {
        assertThat(Extras.calcular(COM_LIMITE, 2, null, 10_520, PREVISTA, PREVISTA).kmExcedente()).isNull();
        assertThat(Extras.calcular(COM_LIMITE, 2, 10_000, null, PREVISTA, PREVISTA).kmExcedente()).isNull();
    }

    @Test
    void atrasoArredondaParaCima() {
        // 2 h e 1 min depois -> 3 h × R$ 25,00 = R$ 75,00
        Extras e = Extras.calcular(COM_LIMITE, 2, null, null, PREVISTA, PREVISTA.plusHours(2).plusMinutes(1));
        assertThat(e.horasAtraso()).isEqualTo(3);
        assertThat(e.valorAtraso()).isEqualByComparingTo("75.00");
        assertThat(e.valorExtras()).isEqualByComparingTo("75.00");
    }

    @Test
    void atrasoDeHoraExataNaoSobe() {
        assertThat(Extras.calcular(COM_LIMITE, 2, null, null, PREVISTA, PREVISTA.plusHours(3)).horasAtraso())
                .isEqualTo(3);
        assertThat(Extras.calcular(COM_LIMITE, 2, null, null, PREVISTA, PREVISTA.plusMinutes(1)).horasAtraso())
                .isEqualTo(1);
    }

    @Test
    void atrasoZeroNaHoraOuAntes() {
        Extras naHora = Extras.calcular(COM_LIMITE, 2, null, null, PREVISTA, PREVISTA);
        assertThat(naHora.horasAtraso()).isZero();
        assertThat(naHora.valorAtraso()).isEqualByComparingTo("0.00");
        Extras antes = Extras.calcular(COM_LIMITE, 2, null, null, PREVISTA, PREVISTA.minusHours(5));
        assertThat(antes.horasAtraso()).isZero();
        assertThat(antes.valorAtraso()).isEqualByComparingTo("0.00");
    }

    @Test
    void semTaxaDeAtrasoNaoCalculaAtraso() {
        Extras e = Extras.calcular(SEM_REGRAS, 2, null, null, PREVISTA, PREVISTA.plusHours(4));
        assertThat(e.horasAtraso()).isNull();
        assertThat(e.valorAtraso()).isNull();
    }

    @Test
    void somaKmEAtraso() {
        Extras e = Extras.calcular(COM_LIMITE, 2, 10_000, 10_520, PREVISTA, PREVISTA.plusHours(3));
        assertThat(e.valorExtras()).isEqualByComparingTo("171.00");
        assertThat(e.valorExtras().scale()).isEqualTo(2);
    }

    @Test
    void pedidoAntigoSemRegrasFicaSemExtras() {
        Extras e = Extras.calcular(SEM_REGRAS, 2, 10_000, 20_000, PREVISTA, PREVISTA.plusDays(1));
        assertThat(e.kmExcedente()).isNull();
        assertThat(e.horasAtraso()).isNull();
        assertThat(e.valorExtras()).isEqualByComparingTo("0.00");
    }

    @Test
    void valorDoKmComArredondamentoHalfUp() {
        // 3 km × R$ 0,555 = 1,665 -> R$ 1,67
        RegrasDoAluguel r = new RegrasDoAluguel(null, false, 100, new BigDecimal("0.555"), null, null);
        assertThat(Extras.calcular(r, 1, 0, 103, PREVISTA, PREVISTA).valorKmExtra()).isEqualByComparingTo("1.67");
    }

    @Test
    void combustivelMesmoNivelComparaComARetirada() {
        assertThat(Extras.combustivelAbaixo(RegraCombustivel.MESMO_NIVEL, NivelCombustivel.METADE,
                NivelCombustivel.UM_QUARTO)).isTrue();
        assertThat(Extras.combustivelAbaixo(RegraCombustivel.MESMO_NIVEL, NivelCombustivel.METADE,
                NivelCombustivel.METADE)).isFalse();
        assertThat(Extras.combustivelAbaixo(RegraCombustivel.MESMO_NIVEL, NivelCombustivel.METADE,
                NivelCombustivel.CHEIO)).isFalse();
        // Sem o nível da retirada não há com o que comparar
        assertThat(Extras.combustivelAbaixo(RegraCombustivel.MESMO_NIVEL, null, NivelCombustivel.VAZIO)).isFalse();
    }

    @Test
    void combustivelTanqueCheioExigeCheio() {
        assertThat(Extras.combustivelAbaixo(RegraCombustivel.TANQUE_CHEIO, NivelCombustivel.METADE,
                NivelCombustivel.TRES_QUARTOS)).isTrue();
        assertThat(Extras.combustivelAbaixo(RegraCombustivel.TANQUE_CHEIO, null, NivelCombustivel.CHEIO)).isFalse();
        assertThat(Extras.combustivelAbaixo(RegraCombustivel.TANQUE_CHEIO, null, NivelCombustivel.TRES_QUARTOS))
                .isTrue();
    }

    @Test
    void semRegraDeCombustivelNaoAvisa() {
        assertThat(Extras.combustivelAbaixo(RegraCombustivel.SEM_REGRA, NivelCombustivel.CHEIO,
                NivelCombustivel.VAZIO)).isFalse();
        assertThat(Extras.combustivelAbaixo(null, NivelCombustivel.CHEIO, NivelCombustivel.VAZIO)).isFalse();
        assertThat(Extras.combustivelAbaixo(RegraCombustivel.TANQUE_CHEIO, NivelCombustivel.CHEIO, null)).isFalse();
    }
}

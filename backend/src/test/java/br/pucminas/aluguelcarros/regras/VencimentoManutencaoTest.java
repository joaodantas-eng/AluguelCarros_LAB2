package br.pucminas.aluguelcarros.regras;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class VencimentoManutencaoTest {

    private static final LocalDate HOJE = LocalDate.parse("2026-12-10");

    @Test
    void pelaDataVenceA15DiasOuMenos() {
        assertThat(VencimentoManutencao.vencendo(LocalDate.parse("2026-12-25"), null, HOJE, null)).isTrue();
        assertThat(VencimentoManutencao.vencendo(LocalDate.parse("2026-12-26"), null, HOJE, null)).isFalse();
        assertThat(VencimentoManutencao.vencendo(LocalDate.parse("2026-12-01"), null, HOJE, null)).isTrue();
    }

    @Test
    void peloKmVenceA500KmOuMenos() {
        assertThat(VencimentoManutencao.vencendo(null, 42000, HOJE, 41500)).isTrue();
        assertThat(VencimentoManutencao.vencendo(null, 42001, HOJE, 41500)).isFalse();
        assertThat(VencimentoManutencao.vencendo(null, 41000, HOJE, 41500)).isTrue();
        // Km atual desconhecido não vence pelo km
        assertThat(VencimentoManutencao.vencendo(null, 1000, HOJE, null)).isFalse();
    }

    @Test
    void qualquerUmDosDoisBasta() {
        assertThat(VencimentoManutencao.vencendo(LocalDate.parse("2027-06-01"), 42000, HOJE, 41500)).isTrue();
        assertThat(VencimentoManutencao.vencendo(LocalDate.parse("2026-12-20"), 90000, HOJE, 41500)).isTrue();
        assertThat(VencimentoManutencao.vencendo(LocalDate.parse("2027-06-01"), 90000, HOJE, 41500)).isFalse();
    }

    @Test
    void kmAtualEOMaiorDosDois() {
        assertThat(VencimentoManutencao.kmAtual(41500, 41200)).isEqualTo(41500);
        assertThat(VencimentoManutencao.kmAtual(null, 41200)).isEqualTo(41200);
        assertThat(VencimentoManutencao.kmAtual(null, null)).isNull();
    }
}

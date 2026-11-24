package br.pucminas.aluguelcarros.vitrine;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Nomes simplificados que a vitrine mostra no lugar dos nomes crus da tabela FIPE. */
class NomeVeiculoTest {

    @Test
    void marcas() {
        assertThat(NomeVeiculo.marca("GM - Chevrolet")).isEqualTo("Chevrolet");
        assertThat(NomeVeiculo.marca("VW - VolksWagen")).isEqualTo("VolksWagen");
        assertThat(NomeVeiculo.marca("FIAT")).isEqualTo("Fiat");
        assertThat(NomeVeiculo.marca("BMW")).isEqualTo("BMW");
        assertThat(NomeVeiculo.marca("Hyundai")).isEqualTo("Hyundai");
    }

    @Test
    void modelos() {
        assertThat(NomeVeiculo.modelo("ONIX HATCH 1.0 12V Flex 5p Mec.")).isEqualTo("Onix");
        assertThat(NomeVeiculo.modelo("Creta 2.0 16V Flex Aut.")).isEqualTo("Creta");
        assertThat(NomeVeiculo.modelo("COMPASS LONGITUDE 2.0 4x2 Flex 16V Aut.")).isEqualTo("Compass Longitude");
        assertThat(NomeVeiculo.modelo("HB20 Sense 1.0 Flex 12V Mec.")).isEqualTo("HB20 Sense");
        assertThat(NomeVeiculo.modelo("SW4 SRX 2.8 4x4 Diesel Aut.")).isEqualTo("SW4 SRX");
        assertThat(NomeVeiculo.modelo("Onix")).isEqualTo("Onix");
    }
}

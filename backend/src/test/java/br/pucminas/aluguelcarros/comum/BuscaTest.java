package br.pucminas.aluguelcarros.comum;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BuscaTest {

    @Test
    void celularColadoComCodigoDoPaisPerdeO55() {
        assertThat(Busca.semCodigoDoPais(Busca.soDigitos("+55 31 98888-7777"))).isEqualTo("31988887777");
        assertThat(Busca.semCodigoDoPais("553130001500")).isEqualTo("3130001500");
    }

    @Test
    void numeroSemCodigoDoPaisFicaIgual() {
        assertThat(Busca.semCodigoDoPais("31988887777")).isEqualTo("31988887777");
        assertThat(Busca.semCodigoDoPais("5529982247")).isEqualTo("5529982247");
        assertThat(Busca.semCodigoDoPais("552")).isEqualTo("552");
    }
}

package br.pucminas.aluguelcarros.regras;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;

class CpfTest {

    @Test
    void tiraPontosETraco() {
        assertThat(Cpf.normalizar(" 123.456.789-00 ")).isEqualTo("12345678900");
    }

    @Test
    void recusaQuantidadeErradaDeDigitos() {
        assertThatThrownBy(() -> Cpf.normalizar("123.456.789"))
            .isInstanceOf(RegraNegocioException.class)
            .hasMessage("CPF inválido");
        assertThatThrownBy(() -> Cpf.normalizar(null))
            .isInstanceOf(RegraNegocioException.class)
            .hasMessage("CPF inválido");
    }
}

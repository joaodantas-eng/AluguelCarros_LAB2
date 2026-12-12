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

    @Test
    void confereOsDoisDigitosVerificadores() {
        assertThat(Cpf.valido("52998224725")).isTrue();
        assertThat(Cpf.valido("529.982.247-25")).isTrue();
        assertThat(Cpf.valido("52998224724")).isFalse();
        assertThat(Cpf.valido("52998224715")).isFalse();
    }

    @Test
    void recusaOnzeDigitosIguaisEFormatoErrado() {
        assertThat(Cpf.valido("11111111111")).isFalse();
        assertThat(Cpf.valido("00000000000")).isFalse();
        assertThat(Cpf.valido("123")).isFalse();
        assertThat(Cpf.valido(null)).isFalse();
    }

    @Test
    void osCpfsDeTesteDoCadastroSaoValidos() {
        assertThat(Cpf.valido("71460238001")).isTrue();
        assertThat(Cpf.valido("38512099402")).isTrue();
    }

    @Test
    void exigirValidoDevolveSoOsDigitosOuRecusaComAMensagemCerta() {
        assertThat(Cpf.exigirValido(" 529.982.247-25 ")).isEqualTo("52998224725");
        assertThatThrownBy(() -> Cpf.exigirValido("52998224724"))
            .isInstanceOf(RegraNegocioException.class)
            .hasMessage("Confira o CPF: os números não formam um CPF válido.");
        assertThatThrownBy(() -> Cpf.exigirValido("123"))
            .isInstanceOf(RegraNegocioException.class)
            .hasMessage("Confira o CPF: os números não formam um CPF válido.");
    }
}

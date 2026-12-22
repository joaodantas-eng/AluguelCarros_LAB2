package br.pucminas.aluguelcarros.regras;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;

class CnpjTest {

    @Test
    void aceitaComOuSemPontuacao() {
        assertThat(Cnpj.exigirValido("11.222.333/0001-81")).isEqualTo("11222333000181");
        assertThat(Cnpj.exigirValido(" 11222333000181 ")).isEqualTo("11222333000181");
    }

    // Exemplo publicado pela Receita Federal para o CNPJ com letras
    @Test
    void aceitaOFormatoNovoComLetras() {
        assertThat(Cnpj.exigirValido("12.abc.345/01de-35")).isEqualTo("12ABC34501DE35");
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "11222333000180", "1122233300018", "00000000000000", "12ABC34501DE36", "12ABC34501DEAA" })
    void recusaOQueNaoECnpj(String cnpj) {
        assertThatThrownBy(() -> Cnpj.exigirValido(cnpj)).isInstanceOf(RegraNegocioException.class)
                .hasMessage(Cnpj.MENSAGEM_INVALIDO);
    }
}

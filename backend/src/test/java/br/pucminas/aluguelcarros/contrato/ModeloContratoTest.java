package br.pucminas.aluguelcarros.contrato;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;

class ModeloContratoTest {

    @Test
    void preencherTrocaOCampo() {
        String texto = ModeloContrato.preencher("Cliente: {cliente.nome}.", Map.of("cliente.nome", "Maria Souza"));
        assertThat(texto).isEqualTo("Cliente: Maria Souza.");
    }

    @Test
    void preencherComValorNuloOuEmBrancoDaNaoSeAplica() {
        Map<String, String> valores = new HashMap<>();
        valores.put("pedido.caucao", null);
        valores.put("carro.cor", "   ");
        assertThat(ModeloContrato.preencher("Caução: {pedido.caucao}", valores)).isEqualTo("Caução: não se aplica");
        assertThat(ModeloContrato.preencher("Cor: {carro.cor}", valores)).isEqualTo("Cor: não se aplica");
        assertThat(ModeloContrato.preencher("Cor: {carro.cor}", Map.of())).isEqualTo("Cor: não se aplica");
    }

    @Test
    void validarRecusaCampoDesconhecido() {
        assertThatThrownBy(() -> ModeloContrato.validar("Contato: {cliente.email} fim"))
            .isInstanceOf(RegraNegocioException.class)
            .hasMessage("Campo desconhecido no contrato: {cliente.email}");
    }

    @Test
    void validarRecusaTextoVazioOuGrande() {
        assertThatThrownBy(() -> ModeloContrato.validar("   ")).hasMessage("Escreva o texto do contrato");
        assertThatThrownBy(() -> ModeloContrato.validar(null)).hasMessage("Escreva o texto do contrato");
        assertThatThrownBy(() -> ModeloContrato.validar("a".repeat(50001)))
            .hasMessage("O contrato pode ter no máximo 50000 caracteres");
        assertThatCode(() -> ModeloContrato.validar("a".repeat(50000))).doesNotThrowAnyException();
    }

    @Test
    void validarAceitaOPadrao() {
        assertThatCode(() -> ModeloContrato.validar(ModeloContrato.padrao())).doesNotThrowAnyException();
    }

    @Test
    void padraoTemTodosOsCampos() {
        String padrao = ModeloContrato.padrao();
        for (String campo : ModeloContrato.CAMPOS) {
            assertThat(padrao).as(campo).contains("{" + campo + "}");
        }
    }
}

package br.pucminas.aluguelcarros.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

class TratadorDeErrosTest {

    private final TratadorDeErros tratador = new TratadorDeErros();

    @Test
    void conflitoDeVersaoViraConflito409() {
        var resposta = tratador.conflitoDeVersao(new ObjectOptimisticLockingFailureException(Object.class, 1L));
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(resposta.getBody()).containsEntry("mensagem",
                "Este pedido acabou de ser alterado por outra pessoa. Atualize a página e tente de novo.");
    }

    @Test
    void erroInesperadoViraMensagemGenerica500() throws Exception {
        var resposta = tratador.inesperado(new IllegalStateException("detalhe interno"));
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(resposta.getBody()).containsEntry("mensagem", "Algo deu errado. Tente de novo em instantes.");
    }

    @Test
    void erroDoSpringComStatusProprioNaoViraErro500() {
        var erro = new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND);
        assertThatThrownBy(() -> tratador.inesperado(erro)).isSameAs(erro);
    }

    @Test
    void fotoAcimaDoLimiteDoMultipartVira400ComTextoDaFoto() {
        var requisicao = new org.springframework.mock.web.MockHttpServletRequest("POST", "/api/locadora/automoveis/2/fotos");
        var resposta = tratador.arquivoGrandeDemais(new org.springframework.web.multipart.MaxUploadSizeExceededException(5L * 1024 * 1024), requisicao);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resposta.getBody()).containsEntry("mensagem", "A foto pode ter no máximo 5 MB");
    }

    @Test
    void logoAcimaDoLimiteDoMultipartVira400ComTextoDoLogo() {
        var requisicao = new org.springframework.mock.web.MockHttpServletRequest("PUT", "/api/locadora/configuracoes/logo");
        var resposta = tratador.arquivoGrandeDemais(new org.springframework.web.multipart.MaxUploadSizeExceededException(5L * 1024 * 1024), requisicao);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resposta.getBody()).containsEntry("mensagem", "O logo pode ter no máximo 1 MB");
    }

    @Test
    void contratoAcimaDoLimiteDoMultipartVira400ComTextoDoContrato() {
        var requisicao = new org.springframework.mock.web.MockHttpServletRequest("POST", "/api/cliente/pedidos/3/contrato/assinado");
        var resposta = tratador.arquivoGrandeDemais(new org.springframework.web.multipart.MaxUploadSizeExceededException(10L * 1024 * 1024), requisicao);
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resposta.getBody()).containsEntry("mensagem", "O contrato pode ter no máximo 10 MB");
    }

    @Test
    void travaOcupadaViraConflitoComMensagemGenerica() {
        var resposta = tratador.travaOcupada(new org.springframework.dao.PessimisticLockingFailureException("trava"));
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(resposta.getBody()).containsEntry("mensagem",
                "Outra pessoa está mexendo nisto agora. Atualize a página e tente de novo.");
    }

    @Test
    void conflitoDoContratoContinuaComAMensagemDoContrato() {
        var resposta = tratador.conflito(new ConflitoException(
                "Outra pessoa alterou este contrato agora. Atualize a página e tente de novo."));
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(resposta.getBody()).containsEntry("mensagem",
                "Outra pessoa alterou este contrato agora. Atualize a página e tente de novo.");
    }
}

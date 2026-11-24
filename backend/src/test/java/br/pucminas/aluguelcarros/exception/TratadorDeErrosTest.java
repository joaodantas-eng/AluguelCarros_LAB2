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
    void arquivoAcimaDoLimiteDoMultipartVira400() {
        var resposta = tratador.arquivoGrandeDemais(new org.springframework.web.multipart.MaxUploadSizeExceededException(5L * 1024 * 1024));
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resposta.getBody()).containsEntry("mensagem", "A foto pode ter no máximo 5 MB");
    }
}

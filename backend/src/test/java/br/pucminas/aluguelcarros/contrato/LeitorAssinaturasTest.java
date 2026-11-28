package br.pucminas.aluguelcarros.contrato;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import br.pucminas.aluguelcarros.contrato.LeitorAssinaturas.Conferencia;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;

class LeitorAssinaturasTest {

    private static final byte[] GERADO = GeradorContratoPdf.gerar("Cláusula 1\n\nTexto do contrato.", "ABCD2345", 7L,
            null, null);

    @Test
    void contaAsAssinaturas() {
        byte[] umaVez = PdfAssinadoDeTeste.assinar(GERADO);
        assertThat(LeitorAssinaturas.contar(GERADO)).isZero();
        assertThat(LeitorAssinaturas.contar(umaVez)).isEqualTo(1);
        assertThat(LeitorAssinaturas.contar(PdfAssinadoDeTeste.assinar(umaVez))).isEqualTo(2);
    }

    @Test
    void bytesQueNaoSaoPdfDaoErro() {
        assertThatThrownBy(() -> LeitorAssinaturas.contar("não sou pdf".getBytes(StandardCharsets.UTF_8)))
            .isInstanceOf(RegraNegocioException.class).hasMessage("Envie o contrato em PDF");
        assertThatThrownBy(() -> LeitorAssinaturas.contar("%PDF-1.7 quebrado".getBytes(StandardCharsets.UTF_8)))
            .isInstanceOf(RegraNegocioException.class).hasMessage("Envie o contrato em PDF");
        assertThatThrownBy(() -> LeitorAssinaturas.contar(new byte[0]))
            .isInstanceOf(RegraNegocioException.class).hasMessage("Envie o contrato em PDF");
    }

    @Test
    void versaoIncrementalConferePelosBytes() {
        byte[] assinado = PdfAssinadoDeTeste.assinar(GERADO);
        // O assinado começa com o original: é isso que o caminho POR_BYTES confere
        assertThat(Arrays.equals(assinado, 0, GERADO.length, GERADO, 0, GERADO.length)).isTrue();
        assertThat(LeitorAssinaturas.ehVersaoDe(assinado, GERADO, "ABCD2345")).isEqualTo(Conferencia.POR_BYTES);
        byte[] final2 = PdfAssinadoDeTeste.assinar(assinado);
        assertThat(LeitorAssinaturas.ehVersaoDe(final2, assinado, "ABCD2345")).isEqualTo(Conferencia.POR_BYTES);
    }

    @Test
    void pdfRegravadoInteiroConferePeloCodigo() {
        byte[] regravado = PdfAssinadoDeTeste.regravar(GERADO);
        assertThat(Arrays.equals(regravado, 0, GERADO.length, GERADO, 0, GERADO.length)).isFalse();
        assertThat(LeitorAssinaturas.ehVersaoDe(regravado, GERADO, "ABCD2345")).isEqualTo(Conferencia.POR_CODIGO);
    }

    @Test
    void pdfDeOutroPedidoNaoConfere() {
        byte[] outro = PdfAssinadoDeTeste.assinar(GeradorContratoPdf.gerar("Outro contrato.", "ZZZZ9999", 8L, null, null));
        assertThat(LeitorAssinaturas.ehVersaoDe(outro, GERADO, "ABCD2345")).isEqualTo(Conferencia.NAO_CONFERE);
    }
}

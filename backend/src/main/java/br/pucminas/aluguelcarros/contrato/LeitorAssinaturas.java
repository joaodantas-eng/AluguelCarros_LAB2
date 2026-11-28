package br.pucminas.aluguelcarros.contrato;

import java.io.IOException;
import java.util.Arrays;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;

/**
 * Lê o PDF assinado que volta do gov.br: conta as assinaturas e confere se é o contrato deste pedido.
 * Não valida o certificado (isso é do validador oficial, validar.iti.gov.br).
 */
public final class LeitorAssinaturas {

    static final String NAO_E_PDF = "Envie o contrato em PDF";

    /** Como o arquivo assinado foi reconhecido como versão do anterior. */
    public enum Conferencia {
        /** O assinado começa com os bytes do anterior (atualização incremental). */
        POR_BYTES,
        /** Os bytes mudaram, mas o texto traz o código deste contrato. */
        POR_CODIGO,
        NAO_CONFERE
    }

    private LeitorAssinaturas() {
    }

    /** Quantos dicionários de assinatura o PDF tem. Bytes que não são PDF viram erro de regra. */
    public static int contar(byte[] pdf) {
        try (PDDocument doc = abrir(pdf)) {
            return doc.getSignatureDictionaries().size();
        } catch (IOException e) {
            throw new RegraNegocioException(NAO_E_PDF);
        }
    }

    /** Confere primeiro pelos bytes e, se não der, pelo código impresso no cabeçalho. */
    public static Conferencia ehVersaoDe(byte[] assinado, byte[] anterior, String codigo) {
        if (anterior != null && assinado.length >= anterior.length
                && Arrays.equals(assinado, 0, anterior.length, anterior, 0, anterior.length)) {
            return Conferencia.POR_BYTES;
        }
        try (PDDocument doc = abrir(assinado)) {
            String texto = new PDFTextStripper().getText(doc).replaceAll("\\s+", " ");
            return texto.contains("Código do contrato: " + codigo) ? Conferencia.POR_CODIGO : Conferencia.NAO_CONFERE;
        } catch (IOException e) {
            throw new RegraNegocioException(NAO_E_PDF);
        }
    }

    /** O tipo vem dos bytes iniciais %PDF-, nunca do nome do arquivo. */
    static boolean ehPdf(byte[] bytes) {
        return bytes != null && bytes.length >= 5 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D'
                && bytes[3] == 'F' && bytes[4] == '-';
    }

    private static PDDocument abrir(byte[] pdf) throws IOException {
        if (!ehPdf(pdf)) {
            throw new RegraNegocioException(NAO_E_PDF);
        }
        try {
            return Loader.loadPDF(pdf);
        } catch (RuntimeException e) {
            // PDF malformado pode estourar como exceção não verificada dentro do PDFBox
            throw new IOException(e);
        }
    }
}

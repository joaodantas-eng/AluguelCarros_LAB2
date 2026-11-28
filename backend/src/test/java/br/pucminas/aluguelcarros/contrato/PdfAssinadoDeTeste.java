package br.pucminas.aluguelcarros.contrato;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Calendar;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;

/**
 * PDFs assinados para os testes, por atualização incremental (como o assinador do gov.br).
 * A "assinatura" são bytes fixos: o site só conta as assinaturas, não valida o certificado.
 */
final class PdfAssinadoDeTeste {

    private PdfAssinadoDeTeste() {
    }

    /** Acrescenta uma assinatura ao fim do arquivo, sem mexer nos bytes que já existiam. */
    static byte[] assinar(byte[] pdf) {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDSignature assinatura = new PDSignature();
            assinatura.setFilter(PDSignature.FILTER_ADOBE_PPKLITE);
            assinatura.setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED);
            assinatura.setName("Assinante de teste");
            assinatura.setSignDate(Calendar.getInstance());
            doc.addSignature(assinatura, conteudo -> {
                conteudo.readAllBytes();
                return new byte[] {1, 2, 3, 4};
            });
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            doc.saveIncremental(saida);
            return saida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Cliente e locadora: a segunda assinatura vai sobre o arquivo já assinado. */
    static byte[] assinarDuasVezes(byte[] pdf) {
        return assinar(assinar(pdf));
    }

    /** Abre e grava o PDF inteiro de novo: os bytes mudam, mas o texto continua o mesmo. */
    static byte[] regravar(byte[] pdf) {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            doc.save(saida);
            return saida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}

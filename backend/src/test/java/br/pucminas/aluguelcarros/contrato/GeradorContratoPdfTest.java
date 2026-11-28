package br.pucminas.aluguelcarros.contrato;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class GeradorContratoPdfTest {

    private static String texto(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    @Test
    void abreEMostraCodigoEPedido() throws IOException {
        byte[] pdf = GeradorContratoPdf.gerar("Cláusula 1\n\nTexto do contrato.", "ABCD2345", 7L, null, null);
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        String t = texto(pdf);
        assertThat(t).contains("Código do contrato: ABCD2345").contains("ABCD2345").contains("Pedido nº 7")
                .contains("página 1 de 1");
    }

    @Test
    void caractereForaDaWinAnsiViraInterrogacao() throws IOException {
        String t = texto(GeradorContratoPdf.gerar("Olá 😀 ≥ ação", "ABCD2345", 7L, null, null));
        assertThat(t).contains("ação").contains("?");
    }

    @Test
    void textoGrandeGeraVariasPaginas() throws IOException {
        String longo = ("palavra ".repeat(30000 / 8));
        try (PDDocument doc = Loader.loadPDF(GeradorContratoPdf.gerar(longo, "ABCD2345", 7L, null, null))) {
            assertThat(doc.getNumberOfPages()).isGreaterThan(1);
        }
    }

    @Test
    void palavraMuitoLongaEhCortadaSemErro() throws IOException {
        byte[] pdf = GeradorContratoPdf.gerar("a".repeat(300), "ABCD2345", 7L, null, null);
        String t = texto(pdf).replaceAll("(?m)^Código do contrato.*$|^Contrato .* página .*$", "");
        assertThat(t.chars().filter(c -> c == 'a').count()).isEqualTo(300);
    }

    @Test
    void palavraGiganteGeraRapido() throws IOException {
        long ini = System.nanoTime();
        GeradorContratoPdf.gerar("a".repeat(50000), "ABCD2345", 7L, null, null);
        assertThat((System.nanoTime() - ini) / 1_000_000).isLessThan(2000);
    }

    @Test
    void logoPngApareceNaPrimeiraPagina() throws IOException {
        byte[] pdf = GeradorContratoPdf.gerar("Texto", "ABCD2345", 7L, imagem("png"), "image/png");
        assertThat(imagensDaPagina1(pdf)).isEqualTo(1);
    }

    @Test
    void logoWebpApareceNaPrimeiraPagina() throws IOException {
        // WebP lossless de 1x1 pixel
        byte[] webp = java.util.Base64.getDecoder().decode("UklGRhoAAABXRUJQVlA4TA0AAAAvAAAAEAcQERGIiP4HAA==");
        byte[] pdf = GeradorContratoPdf.gerar("Texto", "ABCD2345", 7L, webp, "image/webp");
        assertThat(imagensDaPagina1(pdf)).isEqualTo(1);
    }

    @Test
    void logoIlegivelNaoQuebra() throws IOException {
        byte[] pdf = GeradorContratoPdf.gerar("Texto", "ABCD2345", 7L, new byte[] {1, 2, 3}, "image/webp");
        assertThat(imagensDaPagina1(pdf)).isZero();
        assertThat(texto(pdf)).contains("Texto");
    }

    private static int imagensDaPagina1(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            PDPage pagina = doc.getPage(0);
            PDResources recursos = pagina.getResources();
            int n = 0;
            for (COSName nome : recursos.getXObjectNames()) {
                if (recursos.isImageXObject(nome)) {
                    n++;
                }
            }
            return n;
        }
    }

    private static byte[] imagem(String formato) throws IOException {
        BufferedImage img = new BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, formato, out);
        return out.toByteArray();
    }
}

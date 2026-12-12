package br.pucminas.aluguelcarros.contrato;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import br.pucminas.aluguelcarros.midia.Imagens;

/** Monta o PDF do contrato (A4, Helvetica) a partir do texto já preenchido. */
public final class GeradorContratoPdf {

    private static final float MARGEM = 56f;
    private static final float TAMANHO = 10.5f;
    private static final float ENTRELINHA = 14f;
    private static final float TAMANHO_RODAPE = 8f;
    private static final float BASE_TEXTO = 64f;
    private static final float LOGO_ALTURA_MAX = 48f;
    private static final float LOGO_LARGURA_MAX = 160f;

    static {
        // No jar executável do Spring Boot o ImageIO pode ter registrado os plugins antes do classloader
        // certo existir; sem isto o leitor de WebP não seria encontrado e o logo sumiria do contrato.
        ImageIO.scanForPlugins();
    }

    private GeradorContratoPdf() {
    }

    public static byte[] gerar(String textoPreenchido, String codigo, Long pedidoId, byte[] logo, String logoTipo) {
        try (PDDocument doc = new PDDocument()) {
            PDType1Font normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font negrito = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            float largura = PDRectangle.A4.getWidth() - 2 * MARGEM;
            float topo = PDRectangle.A4.getHeight() - MARGEM;

            PDImageXObject imagem = carregarLogo(doc, logo);
            float logoAltura = 0;
            float logoLargura = 0;
            if (imagem != null) {
                float escala = Math.min(LOGO_ALTURA_MAX / imagem.getHeight(), LOGO_LARGURA_MAX / imagem.getWidth());
                escala = Math.min(escala, 1f);
                logoAltura = imagem.getHeight() * escala;
                logoLargura = imagem.getWidth() * escala;
            }
            // Na primeira página: logo (se houver) e a linha do código antes do texto
            float topoPrimeira = topo - (imagem != null ? logoAltura + 10f : 0f) - 24f;

            List<List<String>> paginas = paginar(textoPreenchido, normal, largura, topoPrimeira, topo);

            for (int i = 0; i < paginas.size(); i++) {
                PDPage pagina = new PDPage(PDRectangle.A4);
                doc.addPage(pagina);
                try (PDPageContentStream cs = new PDPageContentStream(doc, pagina)) {
                    float y = topo;
                    if (i == 0) {
                        if (imagem != null) {
                            cs.drawImage(imagem, MARGEM, y - logoAltura, logoLargura, logoAltura);
                            y -= logoAltura + 10f;
                        }
                        escrever(cs, negrito, 11f, MARGEM, y - 11f,
                                limpar("Código do contrato: " + codigo, negrito));
                        y -= 24f;
                    }
                    y -= TAMANHO;
                    for (String linha : paginas.get(i)) {
                        if (!linha.isEmpty()) {
                            escrever(cs, normal, TAMANHO, MARGEM, y, linha);
                        }
                        y -= ENTRELINHA;
                    }
                    String rodape = limpar("Contrato " + codigo + " · Pedido nº " + pedidoId
                            + " · página " + (i + 1) + " de " + paginas.size(), normal);
                    escrever(cs, normal, TAMANHO_RODAPE, MARGEM, 36f, rodape);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void escrever(PDPageContentStream cs, PDType1Font fonte, float tamanho, float x, float y,
            String texto) throws IOException {
        cs.beginText();
        cs.setFont(fonte, tamanho);
        cs.newLineAtOffset(x, y);
        cs.showText(texto);
        cs.endText();
    }

    // Se o logo não puder ser lido (formato estranho, arquivo quebrado), o contrato sai sem ele
    private static PDImageXObject carregarLogo(PDDocument doc, byte[] logo) {
        if (logo == null || logo.length == 0) {
            return null;
        }
        try {
            // Acima de 40 megapixels nem decodifica (GB de memória); logo antigo, gravado antes do limite
            if (Imagens.grandeDemais(Imagens.dimensoes(logo))) {
                return null;
            }
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(logo));
            return img == null ? null : LosslessFactory.createFromImage(doc, img);
        } catch (Exception | LinkageError | OutOfMemoryError e) {
            return null;
        }
    }

    /** Quebra o texto em linhas que cabem na largura e as distribui em páginas. */
    private static List<List<String>> paginar(String texto, PDType1Font fonte, float largura,
            float topoPrimeira, float topo) throws IOException {
        List<String> linhas = new ArrayList<>();
        String normalizado = (texto == null ? "" : texto).replace("\r\n", "\n").replace('\r', '\n')
                .replace("\t", "    ");
        for (String paragrafo : normalizado.split("\n", -1)) {
            quebrar(limpar(paragrafo, fonte), fonte, largura, linhas);
        }
        List<List<String>> paginas = new ArrayList<>();
        int i = 0;
        boolean primeira = true;
        while (i < linhas.size() || paginas.isEmpty()) {
            float espaco = (primeira ? topoPrimeira : topo) - BASE_TEXTO;
            int cabem = Math.max(1, (int) (espaco / ENTRELINHA));
            int fim = Math.min(linhas.size(), i + cabem);
            paginas.add(new ArrayList<>(linhas.subList(i, fim)));
            i = fim;
            primeira = false;
        }
        return paginas;
    }

    private static void quebrar(String paragrafo, PDType1Font fonte, float largura, List<String> saida)
            throws IOException {
        if (paragrafo.isBlank()) {
            saida.add("");
            return;
        }
        StringBuilder atual = new StringBuilder();
        for (String palavra : paragrafo.trim().split(" +")) {
            String resto = palavra;
            // Palavra mais larga que a linha: corta à força, somando a largura letra a letra (custo linear)
            if (largura(fonte, resto) > largura) {
                if (atual.length() > 0) {
                    saida.add(atual.toString());
                    atual.setLength(0);
                }
                StringBuilder pedaco = new StringBuilder();
                float soma = 0;
                for (int k = 0; k < resto.length(); k++) {
                    float w = largura(fonte, resto.substring(k, k + 1));
                    if (pedaco.length() > 0 && soma + w > largura) {
                        saida.add(pedaco.toString());
                        pedaco.setLength(0);
                        soma = 0;
                    }
                    pedaco.append(resto.charAt(k));
                    soma += w;
                }
                resto = pedaco.toString();
            }
            if (resto.isEmpty()) {
                continue;
            }
            String tentativa = atual.length() == 0 ? resto : atual + " " + resto;
            if (largura(fonte, tentativa) <= largura) {
                atual.setLength(0);
                atual.append(tentativa);
            } else {
                saida.add(atual.toString());
                atual.setLength(0);
                atual.append(resto);
            }
        }
        if (atual.length() > 0) {
            saida.add(atual.toString());
        }
    }

    private static float largura(PDType1Font fonte, String texto) throws IOException {
        return fonte.getStringWidth(texto) / 1000f * TAMANHO;
    }

    /** Troca por "?" o que a fonte não consegue escrever (emoji, símbolos, controles). */
    static String limpar(String texto, PDType1Font fonte) {
        StringBuilder sb = new StringBuilder(texto.length());
        texto.codePoints().forEach(cp -> {
            String c = new String(Character.toChars(cp));
            try {
                if (cp < 32 || cp == 127) {
                    throw new IllegalArgumentException();
                }
                fonte.encode(c);
                sb.append(c);
            } catch (Exception e) {
                sb.append('?');
            }
        });
        return sb.toString();
    }
}

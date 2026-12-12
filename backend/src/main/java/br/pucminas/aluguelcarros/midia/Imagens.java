package br.pucminas.aluguelcarros.midia;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

/**
 * Cuidados com imagens enviadas. Um PNG de poucos KB pode declarar 50.000 × 50.000 pixels e, ao ser
 * decodificado, ocupar GB de memória: por isso as dimensões são lidas só do cabeçalho, e a imagem só é
 * decodificada depois de passar pelo limite de {@link #MAXIMO_DE_PIXELS}.
 */
public final class Imagens {

    /** Acima disso (40 megapixels) a imagem é recusada sem ser decodificada. */
    public static final long MAXIMO_DE_PIXELS = 40_000_000L;
    public static final String GRANDE_DEMAIS = "A imagem é grande demais. Envie uma foto de até 40 megapixels.";

    private static final float QUALIDADE_JPEG = 0.85f;
    private static final int ORIENTACAO_NORMAL = 1;
    private static final int TAG_ORIENTACAO = 0x0112;

    static {
        // No jar do Spring Boot o leitor de WebP (TwelveMonkeys) só é achado se os plugins forem registrados
        // de novo com o classloader certo (mesmo cuidado do GeradorDeIcone e do GeradorContratoPdf)
        ImageIO.scanForPlugins();
    }

    private Imagens() {
    }

    /**
     * Largura e altura lidas só do cabeçalho, sem decodificar os pixels.
     *
     * @throws IllegalArgumentException se os bytes não forem uma imagem que o ImageIO reconheça
     */
    public static Dimension dimensoes(byte[] bytes) {
        try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            ImageReader leitor = leitorPara(entrada);
            try {
                leitor.setInput(entrada, true, true);
                return new Dimension(leitor.getWidth(0), leitor.getHeight(0));
            } finally {
                leitor.dispose();
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalArgumentException("Não foi possível ler o cabeçalho da imagem", e);
        }
    }

    /** Se a imagem passa de {@link #MAXIMO_DE_PIXELS} (lido do cabeçalho). */
    public static boolean grandeDemais(Dimension d) {
        return (long) d.width * d.height > MAXIMO_DE_PIXELS;
    }

    /**
     * Reduz para que o lado maior tenha no máximo {@code ladoMaximo} pixels, mantendo a proporção, e grava em
     * JPEG (qualidade 0,85). Transparência vira fundo branco; a orientação EXIF do celular é aplicada nos
     * pixels (o JPEG novo não leva a marca). Se a imagem já couber, devolve os mesmos bytes, sem mexer.
     * Quem chama confere antes o limite de {@link #MAXIMO_DE_PIXELS}.
     *
     * @throws IllegalArgumentException se a imagem não puder ser decodificada
     */
    public static byte[] reduzir(byte[] bytes, int ladoMaximo) {
        Dimension original = dimensoes(bytes);
        int ladoMaior = Math.max(original.width, original.height);
        if (ladoMaior <= ladoMaximo) {
            return bytes;
        }
        // Decodifica já pulando pixels (no máximo o dobro do tamanho final), para não ocupar a memória
        // da imagem inteira; o resto da redução é feito com interpolação bicúbica
        int pulo = Math.max(1, (int) Math.ceil(ladoMaior / (2.0 * ladoMaximo)));
        BufferedImage lida = decodificar(bytes, pulo);
        double escala = (double) ladoMaximo / ladoMaior;
        int largura = Math.max(1, (int) Math.round(original.width * escala));
        int altura = Math.max(1, (int) Math.round(original.height * escala));

        BufferedImage reduzida = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = reduzida.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, largura, altura);
            g.drawImage(lida, 0, 0, largura, altura, null);
        } finally {
            g.dispose();
        }
        return jpeg(orientar(reduzida, orientacaoExif(bytes)));
    }

    // ---------- apoio ----------

    private static ImageReader leitorPara(ImageInputStream entrada) throws IOException {
        if (entrada == null) {
            throw new IOException("Sem entrada");
        }
        Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
        if (!leitores.hasNext()) {
            throw new IOException("Formato não reconhecido");
        }
        return leitores.next();
    }

    private static BufferedImage decodificar(byte[] bytes, int pulo) {
        try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            ImageReader leitor = leitorPara(entrada);
            try {
                leitor.setInput(entrada, true, true);
                ImageReadParam parametros = leitor.getDefaultReadParam();
                parametros.setSourceSubsampling(pulo, pulo, 0, 0);
                return leitor.read(0, parametros);
            } finally {
                leitor.dispose();
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalArgumentException("Não foi possível decodificar a imagem", e);
        }
    }

    private static byte[] jpeg(BufferedImage imagem) {
        ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        try (ImageOutputStream destino = ImageIO.createImageOutputStream(saida)) {
            escritor.setOutput(destino);
            ImageWriteParam parametros = escritor.getDefaultWriteParam();
            parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            parametros.setCompressionQuality(QUALIDADE_JPEG);
            escritor.write(null, new IIOImage(imagem, null, null), parametros);
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível gravar o JPEG", e);
        } finally {
            escritor.dispose();
        }
        return saida.toByteArray();
    }

    /** Gira ou espelha conforme a marca de orientação EXIF (1 a 8); 1 é "já está certa". */
    private static BufferedImage orientar(BufferedImage imagem, int orientacao) {
        if (orientacao < 2 || orientacao > 8) {
            return imagem;
        }
        int w = imagem.getWidth();
        int h = imagem.getHeight();
        boolean deitada = orientacao >= 5;
        AffineTransform giro = switch (orientacao) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, w, 0); // espelho horizontal
            case 3 -> new AffineTransform(-1, 0, 0, -1, w, h); // 180°
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, h); // espelho vertical
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0); // transposta
            case 6 -> new AffineTransform(0, 1, -1, 0, h, 0); // 90° horário
            case 7 -> new AffineTransform(0, -1, -1, 0, h, w); // transversa
            default -> new AffineTransform(0, -1, 1, 0, 0, w); // 8: 90° anti-horário
        };
        BufferedImage girada = new BufferedImage(deitada ? h : w, deitada ? w : h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = girada.createGraphics();
        try {
            g.drawImage(imagem, giro, null);
        } finally {
            g.dispose();
        }
        return girada;
    }

    /**
     * Marca de orientação do bloco EXIF (APP1) de um JPEG; 1 quando não há, quando não é JPEG ou quando o
     * bloco está quebrado.
     */
    static int orientacaoExif(byte[] b) {
        try {
            if (TipoImagem.detectar(b).orElse(null) != TipoImagem.JPEG) {
                return ORIENTACAO_NORMAL;
            }
            int i = 2;
            while (i + 4 <= b.length && (b[i] & 0xFF) == 0xFF) {
                int marcador = b[i + 1] & 0xFF;
                if (marcador == 0xDA || marcador == 0xD9) {
                    break; // começo dos pixels ou fim do arquivo: não há mais cabeçalho
                }
                int tamanho = u16(b, i + 2, false);
                int inicio = i + 4;
                if (marcador == 0xE1 && tamanho >= 8 && inicio + 6 <= b.length
                        && b[inicio] == 'E' && b[inicio + 1] == 'x' && b[inicio + 2] == 'i' && b[inicio + 3] == 'f') {
                    return orientacaoDoTiff(b, inicio + 6);
                }
                i += 2 + tamanho;
            }
        } catch (RuntimeException e) {
            // bloco EXIF quebrado: trata como sem marca
        }
        return ORIENTACAO_NORMAL;
    }

    private static int orientacaoDoTiff(byte[] b, int tiff) {
        boolean pequenoPrimeiro = b[tiff] == 'I';
        int ifd = tiff + (int) u32(b, tiff + 4, pequenoPrimeiro);
        int entradas = u16(b, ifd, pequenoPrimeiro);
        for (int n = 0; n < entradas; n++) {
            int entrada = ifd + 2 + n * 12;
            if (u16(b, entrada, pequenoPrimeiro) == TAG_ORIENTACAO) {
                return u16(b, entrada + 8, pequenoPrimeiro);
            }
        }
        return ORIENTACAO_NORMAL;
    }

    private static int u16(byte[] b, int i, boolean pequenoPrimeiro) {
        int a = b[i] & 0xFF;
        int c = b[i + 1] & 0xFF;
        return pequenoPrimeiro ? (c << 8) | a : (a << 8) | c;
    }

    private static long u32(byte[] b, int i, boolean pequenoPrimeiro) {
        long alto = u16(b, pequenoPrimeiro ? i + 2 : i, pequenoPrimeiro);
        long baixo = u16(b, pequenoPrimeiro ? i : i + 2, pequenoPrimeiro);
        return (alto << 16) | baixo;
    }
}

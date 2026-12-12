package br.pucminas.aluguelcarros.midia;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

/** Imagens geradas para os testes de mídia e de vistoria. */
public final class ImagensDeTeste {

    private ImagensDeTeste() {
    }

    public static byte[] png(int largura, int altura) {
        return png(new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB));
    }

    public static byte[] png(BufferedImage imagem) {
        return escrever(imagem, "png");
    }

    /** PNG de 1 bit por pixel, todo preto: comprime para poucos KB mesmo com dezenas de megapixels. */
    public static byte[] pngDeCorUnica(int largura, int altura) {
        return escrever(new BufferedImage(largura, altura, BufferedImage.TYPE_BYTE_BINARY), "png");
    }

    /** JPEG de cor única (comprime bem), com uma faixa para não ser trivial. */
    public static byte[] jpeg(int largura, int altura) {
        BufferedImage imagem = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagem.createGraphics();
        g.setColor(new Color(0x3366AA));
        g.fillRect(0, 0, largura, altura);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, largura / 4, altura);
        g.dispose();
        return escrever(imagem, "jpg");
    }

    /** Põe logo depois do início do JPEG um bloco EXIF só com a marca de orientação. */
    public static byte[] comOrientacao(byte[] jpeg, int orientacao) {
        ByteBuffer tiff = ByteBuffer.allocate(26).order(ByteOrder.BIG_ENDIAN);
        tiff.put((byte) 'M').put((byte) 'M').putShort((short) 42).putInt(8); // cabeçalho, IFD no byte 8
        tiff.putShort((short) 1); // uma entrada
        tiff.putShort((short) 0x0112).putShort((short) 3).putInt(1); // orientação, SHORT, 1 valor
        tiff.putShort((short) orientacao).putShort((short) 0);
        tiff.putInt(0); // sem próximo IFD
        byte[] exif = "Exif\0\0".getBytes(StandardCharsets.ISO_8859_1);
        int tamanho = 2 + exif.length + tiff.capacity();
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        saida.write(jpeg, 0, 2); // SOI
        saida.write(0xFF);
        saida.write(0xE1); // APP1
        saida.write(tamanho >> 8);
        saida.write(tamanho & 0xFF);
        saida.writeBytes(exif);
        saida.writeBytes(tiff.array());
        saida.write(jpeg, 2, jpeg.length - 2);
        return saida.toByteArray();
    }

    private static byte[] escrever(BufferedImage imagem, String formato) {
        try {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            ImageIO.write(imagem, formato, saida);
            return saida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}

package br.pucminas.aluguelcarros.midia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** Leitura das dimensões sem decodificar e redução das fotos grandes. */
class ImagensTest {

    @Test
    void dimensoesDeUmaImagemPequena() {
        assertThat(Imagens.dimensoes(ImagensDeTeste.png(1, 1))).isEqualTo(new Dimension(1, 1));
    }

    @Test
    void dimensoesDeUmPngEnormeSemDecodificar() {
        // 7000×6000 = 42 megapixels, de cor única: o arquivo fica pequeno, mas a imagem passa do limite
        byte[] enorme = ImagensDeTeste.pngDeCorUnica(7000, 6000);
        assertThat(enorme.length).isLessThan(1024 * 1024);
        Dimension d = Imagens.dimensoes(enorme);
        assertThat(d).isEqualTo(new Dimension(7000, 6000));
        assertThat((long) d.width * d.height).isGreaterThan(Imagens.MAXIMO_DE_PIXELS);
    }

    @Test
    void bytesQueNaoSaoImagemNaoTemDimensoes() {
        assertThatThrownBy(() -> Imagens.dimensoes("nao sou imagem".getBytes(StandardCharsets.UTF_8)))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void fotoDeCelularSaiComOLadoMaiorDe1600EmJpeg() throws IOException {
        byte[] reduzida = Imagens.reduzir(ImagensDeTeste.jpeg(4000, 3000), 1600);
        assertThat(TipoImagem.detectar(reduzida)).contains(TipoImagem.JPEG);
        BufferedImage lida = ImageIO.read(new ByteArrayInputStream(reduzida));
        assertThat(lida.getWidth()).isEqualTo(1600);
        assertThat(lida.getHeight()).isEqualTo(1200);
    }

    @Test
    void fotoEmPeTambemMantemAProporcao() throws IOException {
        BufferedImage lida = ImageIO.read(new ByteArrayInputStream(
                Imagens.reduzir(ImagensDeTeste.png(1000, 4000), 1600)));
        assertThat(lida.getWidth()).isEqualTo(400);
        assertThat(lida.getHeight()).isEqualTo(1600);
    }

    @Test
    void imagemJaPequenaVoltaComOsMesmosBytes() {
        byte[] pequena = ImagensDeTeste.png(1600, 900);
        assertThat(Imagens.reduzir(pequena, 1600)).isSameAs(pequena);
    }

    @Test
    void pngTransparenteGanhaFundoBranco() throws IOException {
        BufferedImage transparente = new BufferedImage(3200, 1600, BufferedImage.TYPE_INT_ARGB);
        byte[] reduzida = Imagens.reduzir(ImagensDeTeste.png(transparente), 1600);
        BufferedImage lida = ImageIO.read(new ByteArrayInputStream(reduzida));
        Color meio = new Color(lida.getRGB(800, 400));
        assertThat(meio.getRed()).isGreaterThan(245);
        assertThat(meio.getGreen()).isGreaterThan(245);
        assertThat(meio.getBlue()).isGreaterThan(245);
    }

    @Test
    void fotoDeCelularDeitadaNoArquivoSaiEmPe() throws IOException {
        // Celular grava a foto em pé como 4000×3000 com a marca EXIF "girar 90°" (orientação 6);
        // ao reduzir, a marca se perde, então o giro tem que ir para os pixels
        byte[] comExif = ImagensDeTeste.comOrientacao(ImagensDeTeste.jpeg(4000, 3000), 6);
        BufferedImage lida = ImageIO.read(new ByteArrayInputStream(Imagens.reduzir(comExif, 1600)));
        assertThat(lida.getWidth()).isEqualTo(1200);
        assertThat(lida.getHeight()).isEqualTo(1600);
    }
}

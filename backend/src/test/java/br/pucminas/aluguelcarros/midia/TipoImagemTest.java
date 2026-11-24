package br.pucminas.aluguelcarros.midia;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class TipoImagemTest {

    @Test
    void detectaJpegPngWebp() {
        byte[] jpeg = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10 };
        byte[] png = { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0 };
        byte[] webp = { 'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' ' };

        assertThat(TipoImagem.detectar(jpeg)).contains(TipoImagem.JPEG);
        assertThat(TipoImagem.detectar(png)).contains(TipoImagem.PNG);
        assertThat(TipoImagem.detectar(webp)).contains(TipoImagem.WEBP);
        assertThat(TipoImagem.WEBP.getTipoMime()).isEqualTo("image/webp");
    }

    @Test
    void recusaPdfETexto() {
        assertThat(TipoImagem.detectar("%PDF-1.7".getBytes(StandardCharsets.UTF_8))).isEqualTo(Optional.empty());
        assertThat(TipoImagem.detectar("olá".getBytes(StandardCharsets.UTF_8))).isEqualTo(Optional.empty());
    }

    @Test
    void recusaArquivoVazioOuCurtoDemais() {
        assertThat(TipoImagem.detectar(new byte[0])).isEmpty();
        assertThat(TipoImagem.detectar(new byte[] { (byte) 0xFF, (byte) 0xD8 })).isEmpty();
        // RIFF que não é WebP (por exemplo um WAV)
        byte[] wav = { 'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'A', 'V', 'E' };
        assertThat(TipoImagem.detectar(wav)).isEmpty();
    }
}

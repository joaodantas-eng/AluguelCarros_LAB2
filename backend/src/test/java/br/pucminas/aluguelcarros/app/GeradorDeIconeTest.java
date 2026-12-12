package br.pucminas.aluguelcarros.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

import br.pucminas.aluguelcarros.midia.ImagensDeTeste;

/** Desenho dos ícones e nome curto do manifest, sem Spring. */
class GeradorDeIconeTest {

    @Test
    void inicialEAPrimeiraLetraOuNumeroEmMaiuscula() {
        assertThat(GeradorDeIcone.inicial("estrela")).isEqualTo("E");
        assertThat(GeradorDeIcone.inicial("  ágil carros")).isEqualTo("Á");
        assertThat(GeradorDeIcone.inicial("123 Rent")).isEqualTo("1");
        assertThat(GeradorDeIcone.inicial("- * -")).isEqualTo("A");
        assertThat(GeradorDeIcone.inicial(null)).isEqualTo("A");
    }

    @Test
    void soAceita192E512() {
        assertThat(GeradorDeIcone.tamanhoValido(192)).isTrue();
        assertThat(GeradorDeIcone.tamanhoValido(512)).isTrue();
        assertThat(GeradorDeIcone.tamanhoValido(100)).isFalse();
        assertThat(GeradorDeIcone.tamanhoValido(0)).isFalse();
    }

    @Test
    void logoAltoTambemRespeitaAMargem() {
        BufferedImage logo = new BufferedImage(10, 40, BufferedImage.TYPE_INT_RGB); // preto
        BufferedImage icone = GeradorDeIcone.comLogo(logo, 512);
        int margem = (int) (512 * GeradorDeIcone.MARGEM);
        assertThat(new Color(icone.getRGB(256, margem - 2))).isEqualTo(Color.WHITE);
        assertThat(new Color(icone.getRGB(256, margem + 2))).isEqualTo(Color.BLACK);
        assertThat(new Color(icone.getRGB(256, 512 - margem - 3))).isEqualTo(Color.BLACK);
        assertThat(new Color(icone.getRGB(256, 512 - margem + 2))).isEqualTo(Color.WHITE);
    }

    @Test
    void letrasSaoBrancasSobreOFundo() {
        BufferedImage icone = GeradorDeIcone.comLetras("AC", GeradorDeIcone.FUNDO_DA_EQUIPE, 192);
        assertThat(new Color(icone.getRGB(0, 0))).isEqualTo(new Color(0x111111));
        boolean temBranco = false;
        for (int x = 0; x < 192 && !temBranco; x++) {
            temBranco = icone.getRGB(x, 96) == Color.WHITE.getRGB();
        }
        assertThat(temBranco).isTrue();
    }

    @Test
    void logoQueNaoDaParaLerViraSemLogo() {
        assertThat(GeradorDeIcone.ler("quebrado".getBytes(java.nio.charset.StandardCharsets.UTF_8))).isNull();
        // Acima de 40 megapixels nem tenta decodificar (seriam GB de memória): cai na inicial
        assertThat(GeradorDeIcone.ler(ImagensDeTeste.pngDeCorUnica(7000, 6000))).isNull();
        assertThat(GeradorDeIcone.ler(ImagensDeTeste.png(4, 4))).isNotNull();
    }

    @Test
    void nomeCurtoCortaEm12Caracteres() {
        assertThat(ManifestResponse.de("Locadora Estrela do Sul", "/l/x", "#000000", "/api/l/x").shortName())
            .isEqualTo("Locadora Est");
        assertThat(ManifestResponse.de("Curta", "/l/x", "#000000", "/api/l/x").shortName()).isEqualTo("Curta");
        assertThat(ManifestResponse.de("Exatamente12", "/l/x", "#000000", "/api/l/x").shortName())
            .isEqualTo("Exatamente12");
    }
}

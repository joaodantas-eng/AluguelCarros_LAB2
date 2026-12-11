package br.pucminas.aluguelcarros.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.LocadoraLogo;
import br.pucminas.aluguelcarros.repository.LocadoraLogoRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;

/** Instalar como app: manifests e ícones da vitrine de cada locadora e da área da equipe, sem login. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AppIT {

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired LocadoraLogoRepository logos;

    Locadora locadora;
    Locadora inativa;

    @BeforeEach
    void criarDados() {
        locadora = locadoras.save(locadora("Locadora Estrela do Sul", "app-estrela", "77777777000177", "#C8102E"));
        Locadora outra = locadora("App Inativa", "app-inativa", "66666666000166", "#1A5FD0");
        outra.setAtiva(false);
        inativa = locadoras.save(outra);
    }

    @AfterEach
    void apagarDados() {
        List<Long> minhas = List.of(locadora.getId(), inativa.getId());
        logos.deleteAllById(minhas);
        locadoras.deleteAllById(minhas);
    }

    @Test
    void manifestDaVitrine() throws Exception {
        mvc.perform(get("/api/l/app-estrela/manifest.webmanifest"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith("application/manifest+json"))
            .andExpect(jsonPath("$.name").value("Locadora Estrela do Sul"))
            .andExpect(jsonPath("$.short_name").value("Locadora Est"))
            .andExpect(jsonPath("$.start_url").value("/l/app-estrela"))
            .andExpect(jsonPath("$.scope").value("/l/app-estrela"))
            .andExpect(jsonPath("$.display").value("standalone"))
            .andExpect(jsonPath("$.theme_color").value("#C8102E"))
            .andExpect(jsonPath("$.background_color").value("#ffffff"))
            .andExpect(jsonPath("$.icons.length()").value(2))
            .andExpect(jsonPath("$.icons[0].src").value("/api/l/app-estrela/icone-192.png"))
            .andExpect(jsonPath("$.icons[0].sizes").value("192x192"))
            .andExpect(jsonPath("$.icons[0].type").value("image/png"))
            .andExpect(jsonPath("$.icons[1].src").value("/api/l/app-estrela/icone-512.png"))
            .andExpect(jsonPath("$.icons[1].sizes").value("512x512"));
    }

    @Test
    void manifestIgnoraTokenVencido() throws Exception {
        mvc.perform(get("/api/l/app-estrela/manifest.webmanifest").header("Authorization", "Bearer lixo"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/app/equipe.webmanifest").header("Authorization", "Bearer lixo"))
            .andExpect(status().isOk());
    }

    @Test
    void iconeSemLogoEAInicialSobreACorDaMarca() throws Exception {
        BufferedImage icone = icone("/api/l/app-estrela/icone-192.png");
        assertThat(icone.getWidth()).isEqualTo(192);
        assertThat(icone.getHeight()).isEqualTo(192);
        // O canto é a cor da marca (#C8102E)
        assertThat(new Color(icone.getRGB(2, 2))).isEqualTo(new Color(0xC8102E));
    }

    @Test
    void icone512() throws Exception {
        BufferedImage icone = icone("/api/l/app-estrela/icone-512.png");
        assertThat(icone.getWidth()).isEqualTo(512);
        assertThat(icone.getHeight()).isEqualTo(512);
    }

    @Test
    void iconeComLogoTemFundoBrancoEOLogoNoMeio() throws Exception {
        logos.save(new LocadoraLogo(locadora.getId(), pngPreto(40, 20)));
        locadora.setLogoTipo("image/png");
        locadora.setLogoAtualizadoEm(LocalDateTime.of(2026, 12, 1, 10, 0));
        locadoras.save(locadora);

        BufferedImage icone = icone("/api/l/app-estrela/icone-192.png");
        assertThat(icone.getWidth()).isEqualTo(192);
        // Margem de 12%: o canto fica branco; o centro é o logo (preto)
        assertThat(new Color(icone.getRGB(2, 2))).isEqualTo(Color.WHITE);
        assertThat(new Color(icone.getRGB(10, 96))).isEqualTo(Color.WHITE);
        assertThat(new Color(icone.getRGB(96, 96))).isEqualTo(Color.BLACK);
    }

    @Test
    void trocarOLogoRenovaOIcone() throws Exception {
        BufferedImage semLogo = icone("/api/l/app-estrela/icone-192.png");
        assertThat(new Color(semLogo.getRGB(2, 2))).isEqualTo(new Color(0xC8102E));

        logos.save(new LocadoraLogo(locadora.getId(), pngPreto(10, 10)));
        locadora.setLogoTipo("image/png");
        locadora.setLogoAtualizadoEm(LocalDateTime.of(2026, 12, 2, 10, 0));
        locadoras.save(locadora);

        BufferedImage comLogo = icone("/api/l/app-estrela/icone-192.png");
        assertThat(new Color(comLogo.getRGB(2, 2))).isEqualTo(Color.WHITE);
    }

    @Test
    void outroTamanhoDa404() throws Exception {
        mvc.perform(get("/api/l/app-estrela/icone-100.png")).andExpect(status().isNotFound());
        mvc.perform(get("/api/l/app-estrela/icone-abc.png")).andExpect(status().isNotFound());
        mvc.perform(get("/api/app/icone-100.png")).andExpect(status().isNotFound());
    }

    @Test
    void soOManifestEOsIconesDaEquipeSaoPublicos() throws Exception {
        mvc.perform(get("/api/app/qualquer-coisa")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/app/equipe.webmanifest")).andExpect(status().isOk());
        mvc.perform(get("/api/app/icone-192.png")).andExpect(status().isOk());
    }

    @Test
    void tamanhoComZeroNaFrenteDa404() throws Exception {
        mvc.perform(get("/api/app/icone-0192.png")).andExpect(status().isNotFound());
        mvc.perform(get("/api/l/app-estrela/icone-0512.png")).andExpect(status().isNotFound());
    }

    @Test
    void slugInexistenteOuLocadoraInativaDa404() throws Exception {
        mvc.perform(get("/api/l/nao-existe/manifest.webmanifest")).andExpect(status().isNotFound());
        mvc.perform(get("/api/l/nao-existe/icone-192.png")).andExpect(status().isNotFound());
        mvc.perform(get("/api/l/app-inativa/manifest.webmanifest")).andExpect(status().isNotFound());
        mvc.perform(get("/api/l/app-inativa/icone-192.png")).andExpect(status().isNotFound());
    }

    @Test
    void manifestDaEquipe() throws Exception {
        mvc.perform(get("/api/app/equipe.webmanifest"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith("application/manifest+json"))
            .andExpect(jsonPath("$.name").value("AlugaCar Equipe"))
            .andExpect(jsonPath("$.short_name").value("AlugaCar Equ"))
            .andExpect(jsonPath("$.start_url").value("/equipe"))
            .andExpect(jsonPath("$.scope").value("/equipe"))
            .andExpect(jsonPath("$.display").value("standalone"))
            .andExpect(jsonPath("$.theme_color").value("#111111"))
            .andExpect(jsonPath("$.background_color").value("#ffffff"))
            .andExpect(jsonPath("$.icons[0].src").value("/api/app/icone-192.png"))
            .andExpect(jsonPath("$.icons[1].src").value("/api/app/icone-512.png"));
    }

    @Test
    void iconeDaEquipe() throws Exception {
        BufferedImage icone = icone("/api/app/icone-192.png");
        assertThat(icone.getWidth()).isEqualTo(192);
        assertThat(icone.getHeight()).isEqualTo(192);
        assertThat(new Color(icone.getRGB(2, 2))).isEqualTo(new Color(0x111111));
        assertThat(icone("/api/app/icone-512.png").getWidth()).isEqualTo(512);
    }

    // ---------- apoio ----------

    private BufferedImage icone(String url) throws Exception {
        byte[] bytes = mvc.perform(get(url))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"))
            .andReturn().getResponse().getContentAsByteArray();
        BufferedImage imagem = ImageIO.read(new ByteArrayInputStream(bytes));
        assertThat(imagem).isNotNull();
        return imagem;
    }

    private static byte[] pngPreto(int largura, int altura) throws IOException {
        BufferedImage imagem = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagem.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, largura, altura);
        g.dispose();
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        ImageIO.write(imagem, "png", saida);
        return saida.toByteArray();
    }

    private static Locadora locadora(String nome, String slug, String cnpj, String cor) {
        Locadora l = new Locadora();
        l.setNome(nome);
        l.setSlug(slug);
        l.setCnpj(cnpj);
        l.setCorPrincipal(cor);
        l.setEndereco("Rua Teste, 1");
        l.setTelefone("31999990000");
        l.setWhatsapp("31999990000");
        return l;
    }
}

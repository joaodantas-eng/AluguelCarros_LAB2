package br.pucminas.aluguelcarros.midia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraLogoRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.seguranca.TokenService;
import tools.jackson.databind.ObjectMapper;

/** Fotos dos carros e logo da locadora: envio pela equipe, leitura pública, tipo pelos bytes e isolamento. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MidiaIT {

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired LocadoraLogoRepository logos;
    @Autowired AutomovelRepository automoveis;
    @Autowired FotoAutomovelRepository fotos;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired MidiaService midia;
    @Autowired ObjectMapper json;

    Locadora locadoraA;
    Locadora locadoraB;
    Automovel onix;
    Automovel argo;
    Automovel carroDeB;
    String tokenDono;
    String tokenAtendente;
    String tokenDonoB;

    @BeforeEach
    void criarDados() {
        locadoraA = locadoras.save(locadora("Midia A", "midia-a", "88888888000188"));
        locadoraB = locadoras.save(locadora("Midia B", "midia-b", "99999999000199"));
        onix = automoveis.save(carro(locadoraA, 1, "Onix", "AAA1A11"));
        argo = automoveis.save(carro(locadoraA, 2, "Argo", "AAA2A22"));
        carroDeB = automoveis.save(carro(locadoraB, 1, "Kwid", "BBB1B11"));
        tokenDono = tokens.gerar(funcionario(locadoraA, "dono@midia-a.com", PapelFuncionario.DONO));
        tokenAtendente = tokens.gerar(funcionario(locadoraA, "atendente@midia-a.com", PapelFuncionario.ATENDENTE));
        tokenDonoB = tokens.gerar(funcionario(locadoraB, "dono@midia-b.com", PapelFuncionario.DONO));
    }

    @AfterEach
    void apagarDados() {
        List<Long> minhas = List.of(locadoraA.getId(), locadoraB.getId());
        List<Long> carros = automoveis.findAll().stream()
                .filter(a -> minhas.contains(a.getLocadora().getId())).map(Automovel::getId).toList();
        fotos.findAll().stream().filter(f -> carros.contains(f.getAutomovel().getId())).forEach(fotos::delete);
        logos.deleteAllById(minhas);
        funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> minhas.contains(f.getLocadora().getId())).toList());
        automoveis.deleteAllById(carros);
        locadoras.deleteAllById(minhas);
    }

    @Test
    void enviaFotoEBaixaPelaVitrine() throws Exception {
        byte[] png = png();
        String corpo = mvc.perform(enviarFoto(onix.getId(), "carro.png", png, tokenDono))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.ordem").value(0))
            .andReturn().getResponse().getContentAsString();
        String url = json.readTree(corpo).get("url").asText();
        assertThat(url).startsWith("/api/l/midia-a/fotos/");

        // Sem token
        mvc.perform(get(url))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"))
            .andExpect(header().string("Cache-Control", containsString("immutable")))
            .andExpect(header().string("Cache-Control", containsString("max-age=31536000")))
            .andExpect(content().bytes(png));
    }

    @Test
    void atendenteTambemEnviaFoto() throws Exception {
        mvc.perform(enviarFoto(onix.getId(), "carro.png", png(), tokenAtendente)).andExpect(status().isCreated());
    }

    @Test
    void contentTypeVemDosBytesENaoDoNomeNemDoTipoDeclarado() throws Exception {
        // PNG de verdade enviado como "foto.jpg" com tipo declarado image/jpeg
        MockMultipartFile arquivo = new MockMultipartFile("arquivo", "foto.jpg", "image/jpeg", png());
        String corpo = mvc.perform(comToken(multipart("/api/locadora/automoveis/" + onix.getId() + "/fotos").file(arquivo), tokenDono))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        mvc.perform(get(json.readTree(corpo).get("url").asText()))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"));
    }

    @Test
    void fotoDeOutraLocadoraDa404() throws Exception {
        long id = enviar(onix.getId(), tokenDono);

        mvc.perform(get("/api/l/midia-b/fotos/" + id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/l/nao-existe/fotos/" + id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/l/midia-a/fotos/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/l/midia-a/fotos/" + id)).andExpect(status().isOk());
    }

    @Test
    void rotasPublicasDeMidiaSoAceitamGet() throws Exception {
        long id = enviar(onix.getId(), tokenDono);

        mvc.perform(delete("/api/l/midia-a/fotos/" + id)).andExpect(status().is4xxClientError());
        mvc.perform(post("/api/l/midia-a/fotos/" + id)).andExpect(status().is4xxClientError());
        assertThat(fotos.findById(id)).isPresent();
    }

    @Test
    void pdfComNomeJpgERecusado() throws Exception {
        mvc.perform(enviarFoto(onix.getId(), "carro.jpg", "%PDF-1.7 conteudo".getBytes(StandardCharsets.UTF_8), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Envie uma foto em JPEG, PNG ou WebP"));
        assertThat(fotos.count()).isZero();
    }

    @Test
    void fotoAcimaDe5MbERecusada() throws Exception {
        byte[] grande = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(png(), 0, grande, 0, 8);
        mvc.perform(enviarFoto(onix.getId(), "carro.png", grande, tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A foto pode ter no máximo 5 MB"));
    }

    @Test
    void fotoDe6MbContinuaRecusadaComOLimiteDoContrato() throws Exception {
        // O multipart aceita até 10 MB por causa do contrato; a foto segue limitada a 5 MB no serviço
        byte[] grande = new byte[6 * 1024 * 1024];
        System.arraycopy(png(), 0, grande, 0, 8);
        mvc.perform(enviarFoto(onix.getId(), "carro.png", grande, tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A foto pode ter no máximo 5 MB"));
        assertThat(fotos.count()).isZero();
    }

    @Test
    void nonaFotoERecusada() throws Exception {
        for (int i = 0; i < 8; i++) {
            enviar(onix.getId(), tokenDono);
        }
        mvc.perform(enviarFoto(onix.getId(), "carro.png", png(), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Cada carro pode ter no máximo 8 fotos"));
    }

    @Test
    void fotoPublicaDeCarroDesativadoOuLocadoraInativaDa404() throws Exception {
        long foto = enviar(onix.getId(), tokenDono);
        mvc.perform(get("/api/l/midia-a/fotos/" + foto)).andExpect(status().isOk());

        onix.setAtivo(false);
        automoveis.save(onix);
        mvc.perform(get("/api/l/midia-a/fotos/" + foto)).andExpect(status().isNotFound());

        onix.setAtivo(true);
        automoveis.save(onix);
        mvc.perform(get("/api/l/midia-a/fotos/" + foto)).andExpect(status().isOk());
        locadoraA.setAtiva(false);
        locadoras.save(locadoraA);
        mvc.perform(get("/api/l/midia-a/fotos/" + foto)).andExpect(status().isNotFound());
    }

    @Test
    void envioSemAParteArquivoDa400ComMensagem() throws Exception {
        mvc.perform(comToken(multipart("/api/locadora/automoveis/" + onix.getId() + "/fotos"), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Envie um arquivo"));
        mvc.perform(comToken(multipart(HttpMethod.PUT, "/api/locadora/configuracoes/logo"), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Envie um arquivo"));
    }

    @Test
    void listaEDetalheDaEquipeTrazemAsFotosNaOrdem() throws Exception {
        long a = enviar(onix.getId(), tokenDono);
        long b = enviar(onix.getId(), tokenDono);

        mvc.perform(comToken(get("/api/locadora/automoveis/" + onix.getId()), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fotos[0].id").value(a))
            .andExpect(jsonPath("$.fotos[0].url").value("/api/l/midia-a/fotos/" + a))
            .andExpect(jsonPath("$.fotos[1].id").value(b));

        mvc.perform(comToken(get("/api/locadora/automoveis?size=50"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(onix.getId()))
            .andExpect(jsonPath("$.content[0].fotos.length()").value(2))
            .andExpect(jsonPath("$.content[1].fotos.length()").value(0));
    }

    @Test
    void reordenaEApaga() throws Exception {
        long a = enviar(onix.getId(), tokenDono);
        long b = enviar(onix.getId(), tokenDono);
        long c = enviar(onix.getId(), tokenDono);
        assertThat(midia.fotosDe(onix.getId(), "midia-a")).extracting(FotoResponse::id).containsExactly(a, b, c);

        mvc.perform(comToken(put("/api/locadora/automoveis/" + onix.getId() + "/fotos/ordem"), tokenDono)
                .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[" + c + "," + b + "," + a + "]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(c))
            .andExpect(jsonPath("$[0].ordem").value(0))
            .andExpect(jsonPath("$[1].id").value(b))
            .andExpect(jsonPath("$[1].ordem").value(1))
            .andExpect(jsonPath("$[2].id").value(a))
            .andExpect(jsonPath("$[2].ordem").value(2));
        assertThat(midia.fotosDe(onix.getId(), "midia-a")).extracting(FotoResponse::id).containsExactly(c, b, a);

        mvc.perform(comToken(delete("/api/locadora/automoveis/" + onix.getId() + "/fotos/" + b), tokenDono))
            .andExpect(status().isNoContent());
        List<FotoResponse> restantes = midia.fotosDe(onix.getId(), "midia-a");
        assertThat(restantes).extracting(FotoResponse::id).containsExactly(c, a);
        assertThat(restantes).extracting(FotoResponse::ordem).containsExactly(0, 1);
        mvc.perform(get("/api/l/midia-a/fotos/" + b)).andExpect(status().isNotFound());

        // Foto nova entra no fim, depois da reordenação
        long d = enviar(onix.getId(), tokenDono);
        assertThat(midia.fotosDe(onix.getId(), "midia-a")).extracting(FotoResponse::id).containsExactly(c, a, d);
    }

    @Test
    void ordemIncompletaDa400() throws Exception {
        long a = enviar(onix.getId(), tokenDono);
        long b = enviar(onix.getId(), tokenDono);
        enviar(onix.getId(), tokenDono);

        mvc.perform(comToken(put("/api/locadora/automoveis/" + onix.getId() + "/fotos/ordem"), tokenDono)
                .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[" + b + "," + a + "]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Envie a ordem de todas as fotos do carro"));
        // Repetido ou de outro carro também não vale
        mvc.perform(comToken(put("/api/locadora/automoveis/" + onix.getId() + "/fotos/ordem"), tokenDono)
                .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[" + a + "," + a + "," + b + "]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Envie a ordem de todas as fotos do carro"));
        mvc.perform(comToken(put("/api/locadora/automoveis/" + onix.getId() + "/fotos/ordem"), tokenDono)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void equipeVeFotoDeCarroDesativadoPelaRotaComToken() throws Exception {
        byte[] png = png();
        String corpo = mvc.perform(enviarFoto(onix.getId(), "carro.png", png, tokenDono))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long foto = json.readTree(corpo).get("id").asLong();
        onix.setAtivo(false);
        automoveis.save(onix);
        String rota = "/api/locadora/automoveis/" + onix.getId() + "/fotos/" + foto;

        mvc.perform(comToken(get(rota), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"))
            .andExpect(header().string("Cache-Control", startsWith("private")))
            .andExpect(content().bytes(png));
        // Sem token não entra; a vitrine continua sem mostrar a foto do carro desativado
        mvc.perform(get(rota)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/l/midia-a/fotos/" + foto)).andExpect(status().isNotFound());
    }

    @Test
    void fotoPelaRotaDaEquipeDeOutraLocadoraOuDeOutroCarroDa404() throws Exception {
        long fotoDeA = enviar(onix.getId(), tokenDono);
        long fotoDeB = enviar(carroDeB.getId(), tokenDonoB);

        mvc.perform(comToken(get("/api/locadora/automoveis/" + carroDeB.getId() + "/fotos/" + fotoDeB), tokenDono))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(get("/api/locadora/automoveis/" + onix.getId() + "/fotos/" + fotoDeB), tokenDono))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(get("/api/locadora/automoveis/" + argo.getId() + "/fotos/" + fotoDeA), tokenDono))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(get("/api/locadora/automoveis/" + onix.getId() + "/fotos/" + fotoDeA), tokenDonoB))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(get("/api/locadora/automoveis/" + onix.getId() + "/fotos/" + fotoDeA), tokenDono))
            .andExpect(status().isOk());
    }

    @Test
    void equipeNaoMexeEmFotoDeCarroDeOutraLocadora() throws Exception {
        long fotoDeA = enviar(onix.getId(), tokenDono);
        long fotoDeB = enviar(carroDeB.getId(), tokenDonoB);

        mvc.perform(enviarFoto(carroDeB.getId(), "carro.png", png(), tokenDono)).andExpect(status().isNotFound());
        mvc.perform(comToken(put("/api/locadora/automoveis/" + carroDeB.getId() + "/fotos/ordem"), tokenDono)
                .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[" + fotoDeB + "]}"))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(delete("/api/locadora/automoveis/" + carroDeB.getId() + "/fotos/" + fotoDeB), tokenDono))
            .andExpect(status().isNotFound());
        // Foto de A pela rota do carro de A mas apagando com id de outro carro
        mvc.perform(comToken(delete("/api/locadora/automoveis/" + argo.getId() + "/fotos/" + fotoDeA), tokenDono))
            .andExpect(status().isNotFound());
        assertThat(fotos.findById(fotoDeA)).isPresent();
        assertThat(fotos.findById(fotoDeB)).isPresent();
    }

    @Test
    void fotosDeEmLoteAgrupaPorCarroEDeixaListaVaziaParaQuemNaoTem() {
        long a1 = enviarDireto(onix);
        long a2 = enviarDireto(onix);
        long b1 = enviarDireto(argo);

        // carroDeB não tem foto; um carro de outra locadora pedido com o slug errado também vem vazio
        Map<Long, List<FotoResponse>> mapa = midia.fotosDe(List.of(onix.getId(), argo.getId(), carroDeB.getId()), "midia-a");

        assertThat(mapa).containsOnlyKeys(onix.getId(), argo.getId(), carroDeB.getId());
        assertThat(mapa.get(onix.getId())).extracting(FotoResponse::id).containsExactly(a1, a2);
        assertThat(mapa.get(onix.getId())).extracting(FotoResponse::url)
            .containsExactly("/api/l/midia-a/fotos/" + a1, "/api/l/midia-a/fotos/" + a2);
        assertThat(mapa.get(argo.getId())).extracting(FotoResponse::id).containsExactly(b1);
        assertThat(mapa.get(carroDeB.getId())).isEmpty();
        assertThat(midia.fotosDe(List.<Long>of(), "midia-a")).isEmpty();
    }

    @Test
    void excluirCarroSemPedidosApagaAsFotosAntes() throws Exception {
        long id = enviar(argo.getId(), tokenDono);
        enviar(argo.getId(), tokenDono);

        mvc.perform(comToken(delete("/api/locadora/automoveis/" + argo.getId()), tokenDono))
            .andExpect(status().isNoContent());

        assertThat(automoveis.findById(argo.getId())).isEmpty();
        assertThat(fotos.findById(id)).isEmpty();
        mvc.perform(get("/api/l/midia-a/fotos/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void logoSoDono() throws Exception {
        mvc.perform(enviarLogo(png(), tokenAtendente)).andExpect(status().isForbidden());
        mvc.perform(enviarLogo(png(), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.logoUrl").value(startsWith("/api/l/midia-a/logo?v=")));
        mvc.perform(comToken(delete("/api/locadora/configuracoes/logo"), tokenAtendente)).andExpect(status().isForbidden());
    }

    @Test
    void logoEntregueSemTokenComOMesmoUrlDaVitrine() throws Exception {
        byte[] png = png();
        mvc.perform(enviarLogo(png, tokenDono)).andExpect(status().isOk());

        String url = json.readTree(mvc.perform(get("/api/l/midia-a")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("logoUrl").asText();
        assertThat(url).startsWith("/api/l/midia-a/logo?v=");
        mvc.perform(get("/api/l/midia-a/logo"))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"))
            .andExpect(header().string("Cache-Control", containsString("immutable")))
            .andExpect(content().bytes(png));
        // O logo de uma locadora não aparece na outra
        mvc.perform(get("/api/l/midia-b/logo")).andExpect(status().isNotFound());
    }

    @Test
    void trocarOLogoSubstituiOsBytes() throws Exception {
        mvc.perform(enviarLogo(png(), tokenDono)).andExpect(status().isOk());
        byte[] segundo = png(3, 3);
        mvc.perform(enviarLogo(segundo, tokenDono)).andExpect(status().isOk());

        mvc.perform(get("/api/l/midia-a/logo")).andExpect(status().isOk()).andExpect(content().bytes(segundo));
        assertThat(logos.count()).isEqualTo(1);
    }

    @Test
    void logoAcimaDe1MbRecusado() throws Exception {
        byte[] grande = new byte[1_200_000];
        System.arraycopy(png(), 0, grande, 0, 8);
        mvc.perform(enviarLogo(grande, tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O logo pode ter no máximo 1 MB"));
    }

    @Test
    void logoQueNaoEImagemERecusado() throws Exception {
        mvc.perform(enviarLogo("%PDF-1.7".getBytes(StandardCharsets.UTF_8), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Envie uma foto em JPEG, PNG ou WebP"));
    }

    @Test
    void apagarLogoVoltaParaNulo() throws Exception {
        mvc.perform(enviarLogo(png(), tokenDono)).andExpect(status().isOk());

        mvc.perform(comToken(delete("/api/locadora/configuracoes/logo"), tokenDono)).andExpect(status().isNoContent());

        mvc.perform(get("/api/l/midia-a")).andExpect(status().isOk()).andExpect(jsonPath("$.logoUrl").value((Object) null));
        mvc.perform(get("/api/l/midia-a/logo")).andExpect(status().isNotFound());
        assertThat(logos.findById(locadoraA.getId())).isEmpty();
        // Apagar de novo não dá erro
        mvc.perform(comToken(delete("/api/locadora/configuracoes/logo"), tokenDono)).andExpect(status().isNoContent());
    }

    // ---------- imagens grandes ----------

    @Test
    void fotoDeCelularE4000Por3000AceitaEGravadaCom1600NoLadoMaior() throws Exception {
        byte[] jpeg = ImagensDeTeste.jpeg(4000, 3000);
        String corpo = mvc.perform(enviarFoto(onix.getId(), "carro.jpg", jpeg, tokenDono))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        byte[] gravada = mvc.perform(get(json.readTree(corpo).get("url").asText()))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/jpeg"))
            .andReturn().getResponse().getContentAsByteArray();
        BufferedImage lida = ImageIO.read(new java.io.ByteArrayInputStream(gravada));
        assertThat(lida.getWidth()).isEqualTo(1600);
        assertThat(lida.getHeight()).isEqualTo(1200);
    }

    @Test
    void pngGrandeReduzidoVoltaComoJpeg() throws Exception {
        String corpo = mvc.perform(enviarFoto(onix.getId(), "carro.png", png(3200, 1600), tokenDono))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        mvc.perform(get(json.readTree(corpo).get("url").asText()))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/jpeg"));
    }

    @Test
    void fotoAcimaDe40MegapixelsERecusada() throws Exception {
        mvc.perform(enviarFoto(onix.getId(), "carro.png", ImagensDeTeste.pngDeCorUnica(7000, 6000), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A imagem é grande demais. Envie uma foto de até 40 megapixels."));
        assertThat(fotos.count()).isZero();
    }

    @Test
    void logoAcimaDe40MegapixelsERecusado() throws Exception {
        mvc.perform(enviarLogo(ImagensDeTeste.pngDeCorUnica(7000, 6000), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A imagem é grande demais. Envie uma foto de até 40 megapixels."));
        assertThat(logos.findById(locadoraA.getId())).isEmpty();
    }

    @Test
    void logoComMaisDe2000PixelsDeLadoERecusado() throws Exception {
        mvc.perform(enviarLogo(ImagensDeTeste.pngDeCorUnica(2001, 100), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O logo pode ter no máximo 2000 pixels de lado."));
        mvc.perform(enviarLogo(ImagensDeTeste.pngDeCorUnica(2000, 100), tokenDono)).andExpect(status().isOk());
    }

    // ---------- apoio ----------

    private long enviar(Long automovelId, String token) throws Exception {
        String corpo = mvc.perform(enviarFoto(automovelId, "carro.png", png(), token))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(corpo).get("id").asLong();
    }

    private long enviarDireto(Automovel carro) {
        return midia.adicionarFoto(carro.getLocadora().getId(), carro.getId(),
                new MockMultipartFile("arquivo", "c.png", "image/png", png())).id();
    }

    private AbstractMockHttpServletRequestBuilder<?> enviarFoto(Long automovelId, String nome, byte[] bytes, String token) {
        MockMultipartFile arquivo = new MockMultipartFile("arquivo", nome, "image/jpeg", bytes);
        return comToken(multipart("/api/locadora/automoveis/" + automovelId + "/fotos").file(arquivo), token);
    }

    private AbstractMockHttpServletRequestBuilder<?> enviarLogo(byte[] bytes, String token) {
        MockMultipartFile arquivo = new MockMultipartFile("arquivo", "logo.png", "image/png", bytes);
        return comToken(multipart(HttpMethod.PUT, "/api/locadora/configuracoes/logo").file(arquivo), token);
    }

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B comToken(B requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token);
    }

    private static byte[] png() {
        return png(1, 1);
    }

    private static byte[] png(int largura, int altura) {
        try {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB), "png", saida);
            return saida.toByteArray();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private Funcionario funcionario(Locadora locadora, String email, PapelFuncionario papel) {
        Funcionario f = new Funcionario();
        f.setNome(papel.name());
        f.setEmail(email);
        f.setPapel(papel);
        f.setSenha(encoder.encode("segredo123"));
        f.setLocadora(locadora);
        return funcionarios.save(f);
    }

    private static Locadora locadora(String nome, String slug, String cnpj) {
        Locadora l = new Locadora();
        l.setNome(nome);
        l.setSlug(slug);
        l.setCnpj(cnpj);
        l.setCorPrincipal("#1A5FD0");
        l.setEndereco("Rua Teste, 1");
        l.setTelefone("31999990000");
        l.setWhatsapp("31999990000");
        return l;
    }

    private static Automovel carro(Locadora locadora, int frota, String modelo, String placa) {
        Automovel a = new Automovel();
        a.setLocadora(locadora);
        a.setMarca("Chevrolet");
        a.setModelo(modelo);
        a.setAno(2024);
        a.setCor("Branco");
        a.setPlaca(placa);
        a.setNumeroFrota(frota);
        a.setCategoria(Categoria.HATCH);
        a.setCambio(Cambio.MANUAL);
        a.setLugares(5);
        a.setMalas(2);
        a.setValorDiaria(new BigDecimal("200.00"));
        a.setAtivo(true);
        a.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH));
        return a;
    }
}

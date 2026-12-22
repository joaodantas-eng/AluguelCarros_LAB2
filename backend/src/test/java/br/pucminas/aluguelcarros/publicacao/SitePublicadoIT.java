package br.pucminas.aluguelcarros.publicacao;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** O servidor publicado entrega as telas e a API no mesmo endereço (os arquivos vêm de src/test/resources/static). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SitePublicadoIT {

    @Autowired MockMvc mvc;

    @ParameterizedTest
    @ValueSource(strings = { "/index.html", "/l/estrela", "/l/estrela/carros/3", "/equipe/pedidos", "/plataforma" })
    void asTelasRecebemOIndexSemLogin(String endereco) throws Exception {
        mvc.perform(get(endereco)).andExpect(status().isOk())
                .andExpect(content().string(containsString("tela de teste")))
                .andExpect(header().string("Cache-Control", "no-cache"));
    }

    // O pacote grava todos os arquivos com a data de 1980: com Last-Modified, o navegador nunca veria a versão nova
    @ParameterizedTest
    @ValueSource(strings = { "/index.html", "/l/estrela" })
    void aVersaoNovaDoSiteNaoFicaPresaNaAntiga(String endereco) throws Exception {
        mvc.perform(get(endereco).header("If-Modified-Since", "Fri, 01 Jan 2100 00:00:00 GMT"))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Last-Modified"))
                .andExpect(content().string(containsString("tela de teste")));
    }

    @Test
    void aRaizAbreOIndex() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("index.html"));
    }

    @Test
    void osArquivosComNomeUnicoFicamGuardadosNoNavegador() throws Exception {
        mvc.perform(get("/assets/app-1.js")).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", allOf(containsString("max-age=31536000"), containsString("immutable"))));
        mvc.perform(get("/assets/app-0.js")).andExpect(status().isNotFound());
        mvc.perform(get("/nao-existe.png")).andExpect(status().isNotFound());
    }

    @Test
    void aApiContinuaFechadaENuncaDevolveATela() throws Exception {
        for (String rota : new String[] { "/api", "/api/nao-existe", "/api/locadora/pedidos", "/api/plataforma/locadoras" }) {
            mvc.perform(get(rota)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.mensagem").isNotEmpty());
        }
        mvc.perform(get("/api/l/nao-existe")).andExpect(status().isNotFound()).andExpect(jsonPath("$.mensagem").isNotEmpty());
        mvc.perform(post("/equipe")).andExpect(status().isUnauthorized());
    }

    @Test
    void saudeRespondeSemLogin() throws Exception {
        mvc.perform(get("/api/saude")).andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("ok"));
    }

    @Test
    void asRespostasLevamAsProtecoesDoNavegador() throws Exception {
        mvc.perform(get("/l/estrela").secure(true))
                .andExpect(header().string("Content-Security-Policy", containsString("script-src 'self';")))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().exists("Strict-Transport-Security"));
    }
}

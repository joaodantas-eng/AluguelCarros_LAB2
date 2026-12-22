package br.pucminas.aluguelcarros;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Confere o seed do perfil dev (Locadora Estrela). Contexto próprio: os dados não vazam para outros testes. */
@SpringBootTest(properties = {
        "spring.flyway.locations=classpath:db/migration,classpath:db/dev",
        // banco H2 próprio, para o seed não aparecer nos outros testes
        "spring.datasource.url=jdbc:h2:mem:dados_exemplo;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        // e o H2 também quando a suíte roda no PostgreSQL (testar-no-postgres.sh)
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DadosExemploIT {

    @Autowired MockMvc mvc;

    @Test
    void vitrineDaEstrelaTemOitoCarros() throws Exception {
        mvc.perform(get("/api/l/estrela"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Locadora Estrela"));
        mvc.perform(get("/api/l/estrela/automoveis"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8));
    }

    @Test
    void donoEAtendenteEntramComSenhaDeExemplo() throws Exception {
        login("/api/equipe/login", "{\"email\":\"dono@estrela.test\",\"senha\":\"123456\"}", "DONO");
        login("/api/equipe/login", "{\"email\":\"atendente@estrela.test\",\"senha\":\"123456\"}", "ATENDENTE");
    }

    @Test
    void clienteDeExemploEntra() throws Exception {
        mvc.perform(post("/api/l/estrela/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cpf\":\"12345678900\",\"senha\":\"123456\"}"))
                .andExpect(status().isOk());
    }

    private void login(String url, String corpo, String perfil) throws Exception {
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value(perfil));
    }
}

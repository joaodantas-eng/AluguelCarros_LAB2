package br.pucminas.aluguelcarros.plataforma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.seguranca.LimiteDeTentativas;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTesteConfig;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Painel do administrador da plataforma: login, cadastro de locadora com o dono, desativar e senha do dono. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
@Transactional
class PlataformaIT {

    private static final String SENHA_ADMIN = "senha-de-teste-do-admin";

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired TokenService tokens;
    @Autowired LimiteDeTentativas limite;

    String admin;

    @BeforeEach
    void entrar() throws Exception {
        limite.limpar();
        admin = JsonPath.read(login("/api/plataforma/login", "admin@plataforma.test", SENHA_ADMIN)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.token");
    }

    @AfterEach
    void limparLimite() {
        limite.limpar();
    }

    // ===================== ACESSO =====================

    @Test
    void senhaErradaDa401ECincoErrosBloqueiam() throws Exception {
        for (int i = 0; i < 5; i++) {
            login("/api/plataforma/login", "admin@plataforma.test", "errada").andExpect(status().isUnauthorized());
        }
        login("/api/plataforma/login", "admin@plataforma.test", SENHA_ADMIN).andExpect(status().isTooManyRequests());
    }

    @Test
    void soOAdministradorUsaOPainel() throws Exception {
        cadastrar(corpo()).andExpect(status().isCreated());
        Funcionario dono = funcionarios.buscarPorEmail("carla@serra.test").orElseThrow();
        mvc.perform(get("/api/plataforma/locadoras")).andExpect(status().isUnauthorized());
        mvc.perform(com(get("/api/plataforma/locadoras"), tokens.gerar(dono))).andExpect(status().isForbidden());
        mvc.perform(com(json(post("/api/plataforma/locadoras"), corpo()), tokens.gerar(dono))).andExpect(status().isForbidden());
    }

    @Test
    void oAdministradorNaoEntraNasRotasDasLocadorasNemDosClientes() throws Exception {
        for (String rota : new String[] { "/api/locadora/pedidos", "/api/locadora/clientes", "/api/locadora/configuracoes",
                "/api/cliente/perfil", "/api/cliente/pedidos" }) {
            mvc.perform(com(get(rota), admin)).andExpect(status().isForbidden());
        }
    }

    // ===================== CADASTRO =====================

    @Test
    void cadastraALocadoraEODonoEntraComASenhaProvisoria() throws Exception {
        String resposta = cadastrar(corpo()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.locadora.nome").value("Serra Rent"))
                .andExpect(jsonPath("$.locadora.slug").value("serra-rent"))
                .andExpect(jsonPath("$.locadora.cnpj").value("12ABC34501DE35"))
                .andExpect(jsonPath("$.locadora.whatsapp").value("31988887777"))
                .andExpect(jsonPath("$.locadora.ativa").value(true))
                .andExpect(jsonPath("$.locadora.donoEmail").value("carla@serra.test"))
                .andExpect(jsonPath("$.senha").value(matchesPattern("[A-Za-z0-9]{8}")))
                .andReturn().getResponse().getContentAsString();

        String token = JsonPath.read(login("/api/equipe/login", "carla@serra.test", JsonPath.read(resposta, "$.senha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("DONO"))
                .andExpect(jsonPath("$.slug").value("serra-rent"))
                .andReturn().getResponse().getContentAsString(), "$.token");
        mvc.perform(com(get("/api/locadora/configuracoes"), token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Serra Rent"));
        mvc.perform(get("/api/l/serra-rent")).andExpect(status().isOk());
        mvc.perform(com(get("/api/plataforma/locadoras"), admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].slug").value(hasItem("serra-rent")))
                .andExpect(jsonPath("$[*].senha").isEmpty());
    }

    @Test
    void recusaRepetidosSemGravarNada() throws Exception {
        cadastrar(corpo()).andExpect(status().isCreated());
        long antes = locadoras.count();
        recusa(corpo(), "CNPJ");
        recusa(corpo().replace("12.ABC.345/01DE-35", "11.222.333/0001-81"), "endereço no site");
        recusa(corpo().replace("12.ABC.345/01DE-35", "11.222.333/0001-81").replace("serra-rent", "outra-serra"), "e-mail");
        assertThat(locadoras.count()).isEqualTo(antes);
    }

    @Test
    void recusaDadosInvalidos() throws Exception {
        recusa(corpo().replace("DE-35", "DE-36"), "CNPJ");
        for (String slug : new String[] { "ab", "Serra", "serra rent", "-serra", "serra--rent", "sérra", "../equipe" }) {
            recusa(corpo().replace("serra-rent", slug), "endereço no site");
        }
        recusa(corpo().replace("carla@serra.test", "carla"), "E-mail");
        recusa(corpo().replace("+55 (31) 98888-7777", "98888-7777"), "WhatsApp");
        recusa(corpo().replace("Carla Dias", " "), "dono");
        assertThat(funcionarios.buscarPorEmail("carla@serra.test")).isEmpty();
    }

    // ===================== DESATIVAR E SENHA DO DONO =====================

    @Test
    void desativarTiraAVitrineDoArEReativarTrazDeVolta() throws Exception {
        cadastrar(corpo()).andExpect(status().isCreated());
        Funcionario dono = funcionarios.buscarPorEmail("carla@serra.test").orElseThrow();
        Long id = dono.getLocadora().getId();
        String token = tokens.gerar(dono);

        mudarAtivo(id, false).andExpect(status().isOk()).andExpect(jsonPath("$.ativa").value(false));
        locadoras.flush();
        mvc.perform(get("/api/l/serra-rent")).andExpect(status().isNotFound());
        mvc.perform(com(get("/api/locadora/configuracoes"), token)).andExpect(status().isUnauthorized());

        mudarAtivo(id, true).andExpect(status().isOk()).andExpect(jsonPath("$.ativa").value(true));
        locadoras.flush();
        mvc.perform(get("/api/l/serra-rent")).andExpect(status().isOk());
        mudarAtivo(999999L, false).andExpect(status().isNotFound());
    }

    @Test
    void geraSenhaNovaParaODonoEDerrubaASessaoDele() throws Exception {
        String resposta = cadastrar(corpo()).andReturn().getResponse().getContentAsString();
        String antiga = JsonPath.read(resposta, "$.senha");
        Integer id = JsonPath.read(resposta, "$.locadora.id");
        String token = tokens.gerar(funcionarios.buscarPorEmail("carla@serra.test").orElseThrow());

        String nova = JsonPath.read(mvc.perform(com(post("/api/plataforma/locadoras/" + id + "/senha-do-dono"), admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.senha");

        mvc.perform(com(get("/api/locadora/configuracoes"), token)).andExpect(status().isUnauthorized());
        login("/api/equipe/login", "carla@serra.test", antiga).andExpect(status().isUnauthorized());
        login("/api/equipe/login", "carla@serra.test", nova).andExpect(status().isOk());
    }

    @Test
    void locadoraSemDonoApareceNaListaENaoGeraSenha() throws Exception {
        Locadora l = new Locadora();
        l.setNome("Sem Dono");
        l.setSlug("sem-dono");
        l.setCnpj("55555555000155");
        l.setCorPrincipal("#1A5FD0");
        l.setEndereco("Rua A, 1");
        l.setTelefone("3130001500");
        l.setWhatsapp("31990001500");
        locadoras.saveAndFlush(l);
        assertThat(funcionarios.findFirstByLocadoraIdAndPapelOrderById(l.getId(), PapelFuncionario.DONO)).isEmpty();
        mvc.perform(com(get("/api/plataforma/locadoras"), admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].slug").value(hasItem("sem-dono")));
        mvc.perform(com(post("/api/plataforma/locadoras/" + l.getId() + "/senha-do-dono"), admin))
                .andExpect(status().isNotFound());
    }

    // ===================== AJUDANTES =====================

    private static String corpo() {
        return """
                {"cnpj":"12.ABC.345/01DE-35","nome":" Serra Rent ","slug":"serra-rent","endereco":"Rua das Flores, 10",
                 "telefone":"(31) 3000-1500","whatsapp":"+55 (31) 98888-7777","donoNome":"Carla Dias",
                 "donoEmail":"carla@serra.test"}
                """;
    }

    private void recusa(String corpo, String trecho) throws Exception {
        cadastrar(corpo).andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensagem").value(containsString(trecho)));
    }

    private ResultActions cadastrar(String corpo) throws Exception {
        return mvc.perform(com(json(post("/api/plataforma/locadoras"), corpo), admin));
    }

    private ResultActions mudarAtivo(Long id, boolean ativo) throws Exception {
        return mvc.perform(com(json(patch("/api/plataforma/locadoras/" + id + "/ativo"), "{\"ativo\":" + ativo + "}"), admin));
    }

    private ResultActions login(String rota, String email, String senha) throws Exception {
        return mvc.perform(json(post(rota), "{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}"));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder requisicao, String corpo) {
        return requisicao.contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    private static MockHttpServletRequestBuilder com(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token);
    }
}

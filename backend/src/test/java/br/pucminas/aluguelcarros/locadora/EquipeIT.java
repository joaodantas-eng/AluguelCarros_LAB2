package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTeste;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTesteConfig;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Equipe da locadora (só o dono) e a senha provisória do cliente (dono e atendente). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
@Transactional
class EquipeIT {

    private static final String SENHA = "segredo123";

    // Cada login sai de um IP próprio: as falhas destes testes não somam no limite por IP dos outros
    private static final AtomicInteger PROXIMO_IP = new AtomicInteger(1);

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired ClienteRepository clientes;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;

    Locadora locadoraA;
    Locadora locadoraB;
    Funcionario donoA;
    Funcionario atendenteA;
    Funcionario donoB;
    Cliente clienteA;
    Cliente clienteB;

    @BeforeEach
    void criarDados() {
        locadoraA = locadoras.save(locadora("Equipe A", "equipe-a", "33333333000133"));
        locadoraB = locadoras.save(locadora("Equipe B", "equipe-b", "44444444000144"));
        donoA = funcionarios.save(funcionario(locadoraA, "Dona Alice", "alice@equipe-a.com", PapelFuncionario.DONO));
        atendenteA = funcionarios.save(funcionario(locadoraA, "Beto", "beto@equipe-a.com", PapelFuncionario.ATENDENTE));
        donoB = funcionarios.save(funcionario(locadoraB, "Dono Bruno", "bruno@equipe-b.com", PapelFuncionario.DONO));
        clienteA = clientes.save(cliente(locadoraA, "Ana", "12345678909"));
        clienteB = clientes.save(cliente(locadoraB, "Bia", "98765432100"));
    }

    @AfterEach
    void relogioNormal() {
        relogio.voltarAoNormal();
    }

    // ===================== LISTA =====================

    @Test
    void donoListaSoAEquipeDaPropriaLocadoraSemSenha() throws Exception {
        String corpo = mvc.perform(comToken(get("/api/locadora/equipe"), donoA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].nome").value("Dona Alice"))
            .andExpect(jsonPath("$[0].papel").value("DONO"))
            .andExpect(jsonPath("$[0].ativo").value(true))
            .andExpect(jsonPath("$[1].email").value("beto@equipe-a.com"))
            .andExpect(jsonPath("$[1].papel").value("ATENDENTE"))
            .andReturn().getResponse().getContentAsString();
        assertThat(corpo).doesNotContain("bruno@equipe-b.com").doesNotContainIgnoringCase("senha");
    }

    // ===================== CADASTRO =====================

    @Test
    void donoCadastraAtendenteQueEntraComOEmailEmMinusculas() throws Exception {
        mvc.perform(comToken(post("/api/locadora/equipe"), donoA)
                .content(novo("Carla", "  Carla@Equipe-A.com ", "senhaDaCarla")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nome").value("Carla"))
            .andExpect(jsonPath("$.email").value("carla@equipe-a.com"))
            .andExpect(jsonPath("$.papel").value("ATENDENTE"))
            .andExpect(jsonPath("$.ativo").value(true))
            .andExpect(jsonPath("$.senha").doesNotExist());

        Funcionario carla = funcionarios.buscarPorEmail("carla@equipe-a.com").orElseThrow();
        assertThat(carla.getEmail()).isEqualTo("carla@equipe-a.com");
        assertThat(carla.getLocadora().getId()).isEqualTo(locadoraA.getId());

        mvc.perform(loginEquipe("CARLA@equipe-a.com", "senhaDaCarla"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.perfil").value("ATENDENTE"))
            .andExpect(jsonPath("$.slug").value("equipe-a"));
    }

    @Test
    void emailRepetidoEmQualquerLocadoraDa400() throws Exception {
        mvc.perform(comToken(post("/api/locadora/equipe"), donoA).content(novo("Outro", "Bruno@Equipe-B.com", "senha123")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Já existe alguém da equipe com este e-mail"));
        mvc.perform(comToken(post("/api/locadora/equipe"), donoA).content(novo("Outro", "beto@equipe-a.com", "senha123")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Já existe alguém da equipe com este e-mail"));
    }

    @Test
    void senhaInicialCurtaOuEmailInvalidoDa400() throws Exception {
        mvc.perform(comToken(post("/api/locadora/equipe"), donoA).content(novo("Carla", "carla@equipe-a.com", "12345")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha precisa ter pelo menos 6 caracteres"));
        mvc.perform(comToken(post("/api/locadora/equipe"), donoA).content(novo("Carla", "carla", "senha123")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("E-mail inválido"));
        assertThat(funcionarios.buscarPorEmail("carla@equipe-a.com")).isEmpty();
    }

    // ===================== SÓ O DONO =====================

    @Test
    void atendenteNaoUsaAEquipe() throws Exception {
        mvc.perform(comToken(get("/api/locadora/equipe"), atendenteA))
            .andExpect(status().isForbidden());
        mvc.perform(comToken(post("/api/locadora/equipe"), atendenteA).content(novo("Carla", "carla@equipe-a.com", "senha123")))
            .andExpect(status().isForbidden());
        mvc.perform(comToken(patch("/api/locadora/equipe/" + donoA.getId() + "/ativo"), atendenteA).content("{\"ativo\":false}"))
            .andExpect(status().isForbidden());
        assertThat(funcionarios.buscarPorEmail("carla@equipe-a.com")).isEmpty();
    }

    @Test
    void clienteNaoUsaAEquipe() throws Exception {
        mvc.perform(get("/api/locadora/equipe").header("Authorization", "Bearer " + tokens.gerar(clienteA)))
            .andExpect(status().isForbidden());
    }

    // ===================== ATIVAR E DESATIVAR =====================

    @Test
    void donoNaoPodeSerDesativado() throws Exception {
        mvc.perform(comToken(patch("/api/locadora/equipe/" + donoA.getId() + "/ativo"), donoA).content("{\"ativo\":false}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O dono não pode ser desativado"));
        assertThat(funcionarios.findById(donoA.getId()).orElseThrow().isAtivo()).isTrue();
    }

    @Test
    void desativadoNaoEntraETokenAntigoMorreNaHora() throws Exception {
        relogio.deslocar(Duration.ofSeconds(-2));
        String tokenAntigo = tokens.gerar(atendenteA);
        relogio.voltarAoNormal();
        mvc.perform(get("/api/locadora/clientes").header("Authorization", "Bearer " + tokenAntigo))
            .andExpect(status().isOk());

        mvc.perform(comToken(patch("/api/locadora/equipe/" + atendenteA.getId() + "/ativo"), donoA).content("{\"ativo\":false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ativo").value(false));

        mvc.perform(get("/api/locadora/clientes").header("Authorization", "Bearer " + tokenAntigo))
            .andExpect(status().isUnauthorized());
        // A mesma resposta de credencial inválida, sem revelar que a conta existe
        mvc.perform(loginEquipe("beto@equipe-a.com", SENHA))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos"));

        mvc.perform(comToken(patch("/api/locadora/equipe/" + atendenteA.getId() + "/ativo"), donoA).content("{\"ativo\":true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ativo").value(true));
        mvc.perform(loginEquipe("beto@equipe-a.com", SENHA))
            .andExpect(status().isOk());
        // Reativar não ressuscita o token de antes da desativação
        mvc.perform(get("/api/locadora/clientes").header("Authorization", "Bearer " + tokenAntigo))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void naoMexeNaEquipeDeOutraLocadora() throws Exception {
        mvc.perform(comToken(patch("/api/locadora/equipe/" + atendenteA.getId() + "/ativo"), donoB).content("{\"ativo\":false}"))
            .andExpect(status().isNotFound());
        assertThat(funcionarios.findById(atendenteA.getId()).orElseThrow().isAtivo()).isTrue();
    }

    @Test
    void ativoObrigatorioDa400() throws Exception {
        mvc.perform(comToken(patch("/api/locadora/equipe/" + atendenteA.getId() + "/ativo"), donoA).content("{}"))
            .andExpect(status().isBadRequest());
    }

    // ===================== SENHA PROVISÓRIA =====================

    @Test
    void senhaProvisoriaEntraEDerrubaOTokenAntigo() throws Exception {
        relogio.deslocar(Duration.ofSeconds(-2));
        String tokenAntigo = tokens.gerar(clienteA);
        relogio.voltarAoNormal();

        String corpo = mvc.perform(comToken(post("/api/locadora/clientes/" + clienteA.getId() + "/senha-provisoria"), atendenteA))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String senha = JsonPath.read(corpo, "$.senha");
        // Confere o formato sem imprimir o valor
        assertThat(senha.matches("[ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789]{8}"))
            .as("formato da senha provisória").isTrue();

        mvc.perform(get("/api/cliente/perfil").header("Authorization", "Bearer " + tokenAntigo))
            .andExpect(status().isUnauthorized());
        mvc.perform(loginCliente("12345678909", senha))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.perfil").value("CLIENTE"));
        mvc.perform(loginCliente("12345678909", SENHA))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void donoTambemGeraSenhaProvisoriaEAListaDeClientesNaoMostraSenha() throws Exception {
        mvc.perform(comToken(post("/api/locadora/clientes/" + clienteA.getId() + "/senha-provisoria"), donoA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.senha").isNotEmpty());
        String lista = mvc.perform(comToken(get("/api/locadora/clientes"), donoA))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        assertThat(lista).doesNotContainIgnoringCase("senha");
    }

    @Test
    void senhaProvisoriaDeClienteDeOutraLocadoraDa404() throws Exception {
        String hashAntes = clientes.findById(clienteB.getId()).orElseThrow().getSenha();
        mvc.perform(comToken(post("/api/locadora/clientes/" + clienteB.getId() + "/senha-provisoria"), atendenteA))
            .andExpect(status().isNotFound());
        assertThat(clientes.findById(clienteB.getId()).orElseThrow().getSenha()).isEqualTo(hashAntes);
    }

    @Test
    void clienteNaoGeraSenhaProvisoria() throws Exception {
        mvc.perform(post("/api/locadora/clientes/" + clienteA.getId() + "/senha-provisoria")
                .header("Authorization", "Bearer " + tokens.gerar(clienteA)))
            .andExpect(status().isForbidden());
    }

    // ===================== AUXILIARES =====================

    private MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, Funcionario quem) {
        return requisicao.header("Authorization", "Bearer " + tokens.gerar(quem)).contentType(MediaType.APPLICATION_JSON);
    }

    private static MockHttpServletRequestBuilder loginEquipe(String email, String senha) {
        return doIpProprio(post("/api/equipe/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}"));
    }

    private static MockHttpServletRequestBuilder loginCliente(String cpf, String senha) {
        return doIpProprio(post("/api/l/equipe-a/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"cpf\":\"" + cpf + "\",\"senha\":\"" + senha + "\"}"));
    }

    private static MockHttpServletRequestBuilder doIpProprio(MockHttpServletRequestBuilder requisicao) {
        String ip = "10.77.0." + PROXIMO_IP.getAndIncrement();
        return requisicao.with(r -> {
            r.setRemoteAddr(ip);
            return r;
        });
    }

    private static String novo(String nome, String email, String senha) {
        return "{\"nome\":\"" + nome + "\",\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}";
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

    private Funcionario funcionario(Locadora locadora, String nome, String email, PapelFuncionario papel) {
        Funcionario f = new Funcionario();
        f.setNome(nome);
        f.setEmail(email);
        f.setPapel(papel);
        f.setSenha(encoder.encode(SENHA));
        f.setLocadora(locadora);
        return f;
    }

    private Cliente cliente(Locadora locadora, String nome, String cpf) {
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setCpf(cpf);
        c.setCelular("31988887777");
        c.setSenha(encoder.encode(SENHA));
        c.setLocadora(locadora);
        return c;
    }
}

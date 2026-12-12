package br.pucminas.aluguelcarros.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
@Transactional
class AutenticacaoIT {

    private static final String SENHA = "segredo123";

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;
    @Autowired JwtDecoder decoder;
    @Autowired LimiteDeTentativas limite;

    Locadora locadoraA;
    Locadora locadoraB;
    Cliente clienteA;
    Funcionario donoA;

    @BeforeEach
    void criarDados() {
        locadoraA = locadoras.save(locadora("Locadora A", "locadora-a", "11111111000111"));
        locadoraB = locadoras.save(locadora("Locadora B", "locadora-b", "22222222000122"));
        clienteA = clientes.save(cliente(locadoraA, "Ana", "12345678900"));
        clientes.save(cliente(locadoraB, "Bruno", "98765432100"));

        donoA = new Funcionario();
        donoA.setNome("Dona Alice");
        donoA.setEmail("alice@locadora-a.com");
        donoA.setPapel(PapelFuncionario.DONO);
        donoA.setSenha(encoder.encode(SENHA));
        donoA.setLocadora(locadoraA);
        donoA = funcionarios.save(donoA);
    }

    @BeforeEach
    void zerarTentativas() {
        limite.limpar();
    }

    @AfterEach
    void relogioNormal() {
        relogio.voltarAoNormal();
        limite.limpar();
    }

    @Test
    void clienteEntraComCpfFormatado() throws Exception {
        mvc.perform(post("/api/l/locadora-a/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginCliente("123.456.789-00", SENHA)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.nome").value("Ana"))
            .andExpect(jsonPath("$.perfil").value("CLIENTE"))
            .andExpect(jsonPath("$.slug").value("locadora-a"));
    }

    @Test
    void senhaErradaDa401() throws Exception {
        mvc.perform(post("/api/l/locadora-a/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginCliente("12345678900", "outraSenha")))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").value("CPF ou senha inválidos"));
    }

    @Test
    void mesmoCpfEmOutraLocadoraNaoEntra() throws Exception {
        mvc.perform(post("/api/l/locadora-b/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginCliente("12345678900", SENHA)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").value("CPF ou senha inválidos"));
    }

    @Test
    void clienteDeLocadoraInativaNaoEntra() throws Exception {
        locadoraA.setAtiva(false);
        locadoras.saveAndFlush(locadoraA);

        mvc.perform(post("/api/l/locadora-a/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginCliente("12345678900", SENHA)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").value("CPF ou senha inválidos"));
    }

    @Test
    void equipeEntraComEmail() throws Exception {
        mvc.perform(post("/api/equipe/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginEquipe("alice@locadora-a.com", SENHA)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.perfil").value("DONO"))
            .andExpect(jsonPath("$.slug").value("locadora-a"));
    }

    @Test
    void loginDeClienteIgnoraTokenVencidoNoCabecalho() throws Exception {
        relogio.deslocar(Duration.ofHours(-13));
        String vencido = tokens.gerar(clienteA);
        relogio.voltarAoNormal();

        mvc.perform(post("/api/l/locadora-a/login").header("Authorization", "Bearer " + vencido)
                .contentType(MediaType.APPLICATION_JSON).content(loginCliente("12345678900", SENHA)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loginDaEquipeIgnoraTokenInvalidoNoCabecalho() throws Exception {
        mvc.perform(post("/api/equipe/login").header("Authorization", "Bearer lixo")
                .contentType(MediaType.APPLICATION_JSON).content(loginEquipe("alice@locadora-a.com", SENHA)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.perfil").value("DONO"));
    }

    @Test
    void rotaPublicaIgnoraTokenDeLocadoraDesativada() throws Exception {
        String token = tokens.gerar(clienteA);
        locadoraA.setAtiva(false);
        locadoras.saveAndFlush(locadoraA);

        // Locadora B segue ativa: o token da A (desativada) não pode barrar o login na B
        mvc.perform(post("/api/l/locadora-b/login").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(loginCliente("98765432100", SENHA)))
            .andExpect(status().isOk());
    }

    @Test
    void equipeComSenhaErradaDa401() throws Exception {
        mvc.perform(post("/api/equipe/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginEquipe("alice@locadora-a.com", "errada")))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos"));
    }

    @Test
    void semTokenDa401() throws Exception {
        mvc.perform(get("/api/cliente/pedidos"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void tokenValidoPassaPelaSeguranca() throws Exception {
        // Passar pela segurança chega ao controller de pedidos do cliente (200, não 401/403)
        mvc.perform(get("/api/cliente/pedidos").header("Authorization", "Bearer " + tokens.gerar(clienteA)))
            .andExpect(status().isOk());
    }

    @Test
    void tokenInvalidoDa401() throws Exception {
        String token = tokens.gerar(clienteA);
        String adulterado = token.substring(0, token.length() - 4) + "AAAA";

        mvc.perform(get("/api/cliente/pedidos").header("Authorization", "Bearer " + adulterado))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").isNotEmpty());
        mvc.perform(get("/api/cliente/pedidos").header("Authorization", "Bearer lixo"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void tokenExpiradoDa401() throws Exception {
        relogio.deslocar(Duration.ofHours(-13));
        String token = tokens.gerar(clienteA);
        relogio.voltarAoNormal();

        mvc.perform(get("/api/cliente/pedidos").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void validadeEConferidaPeloRelogioDaAplicacao() throws Exception {
        // Token emitido agora; adiantando o relógio da aplicação em 13h ele já venceu
        String token = tokens.gerar(clienteA);
        relogio.deslocar(Duration.ofHours(13));

        mvc.perform(get("/api/cliente/pedidos").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenValeDozeHorasPeloRelogio() throws Exception {
        // Emitido 11h atrás ainda vale
        relogio.deslocar(Duration.ofHours(-11));
        String token = tokens.gerar(clienteA);
        relogio.voltarAoNormal();

        mvc.perform(get("/api/cliente/pedidos").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }

    @Test
    void tokenDeEquipeEmRotaDeClienteDa403() throws Exception {
        mvc.perform(get("/api/cliente/pedidos").header("Authorization", "Bearer " + tokens.gerar(donoA)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void tokenDeClienteEmRotaDaLocadoraDa403() throws Exception {
        mvc.perform(get("/api/locadora/pedidos").header("Authorization", "Bearer " + tokens.gerar(clienteA)))
            .andExpect(status().isForbidden());
    }

    @Test
    void locadoraDesativadaRecusaTokenJaEmitido() throws Exception {
        String token = tokens.gerar(clienteA);
        mvc.perform(get("/api/cliente/pedidos").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());

        locadoraA.setAtiva(false);
        locadoras.saveAndFlush(locadoraA);

        mvc.perform(get("/api/cliente/pedidos").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void usuarioLogadoLeOsClaimsDoToken() {
        UsuarioLogado logado = UsuarioLogado.de(decoder.decode(tokens.gerar(donoA)));

        assertThat(logado.usuarioId()).isEqualTo(donoA.getId());
        assertThat(logado.locadoraId()).isEqualTo(locadoraA.getId());
        assertThat(logado.perfil()).isEqualTo("DONO");
        assertThat(logado.slug()).isEqualTo("locadora-a");
    }

    // ===================== LIMITE DE TENTATIVAS =====================

    private static final String MUITAS_TENTATIVAS = "Muitas tentativas. Espere 15 minutos e tente de novo.";

    @Test
    void sextaTentativaErradaDa429() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.0.1"))
                .andExpect(status().isUnauthorized());
        }
        mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.0.1"))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.mensagem").value(MUITAS_TENTATIVAS));
        // Bloqueada, a conta não entra nem com a senha certa
        mvc.perform(doIp(loginDeCliente("12345678900", SENHA), "10.0.0.1"))
            .andExpect(status().isTooManyRequests());
    }

    @Test
    void bloqueioAcabaDepoisDeQuinzeMinutos() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.0.2"));
        }
        mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.0.2"))
            .andExpect(status().isTooManyRequests());

        relogio.deslocar(Duration.ofMinutes(15));

        mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.0.2"))
            .andExpect(status().isUnauthorized());
        mvc.perform(doIp(loginDeCliente("12345678900", SENHA), "10.0.0.2"))
            .andExpect(status().isOk());
    }

    @Test
    void tentativasDuranteOBloqueioNaoAumentamOPrazo() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.0.3"));
        }
        relogio.deslocar(Duration.ofMinutes(10));
        mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.0.3"))
            .andExpect(status().isTooManyRequests());

        relogio.deslocar(Duration.ofMinutes(15));
        mvc.perform(doIp(loginDeCliente("12345678900", SENHA), "10.0.0.3"))
            .andExpect(status().isOk());
    }

    @Test
    void contaBloqueadaValeParaQualquerIp() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.1." + i))
                .andExpect(status().isUnauthorized());
        }
        mvc.perform(doIp(loginDeCliente("12345678900", SENHA), "10.0.1.99"))
            .andExpect(status().isTooManyRequests());
    }

    @Test
    void ipComCincoErrosAindaEntra() throws Exception {
        // IP compartilhado (balcão, internet do celular): 5 erros em contas diferentes não travam o IP
        for (int i = 0; i < 5; i++) {
            mvc.perform(doIp(loginDeCliente(String.format("100000000%02d", i), "errada"), "10.0.0.6"))
                .andExpect(status().isUnauthorized());
        }
        mvc.perform(doIp(loginDeCliente("12345678900", SENHA), "10.0.0.6"))
            .andExpect(status().isOk());
    }

    @Test
    void ipBloqueadoValeParaQualquerConta() throws Exception {
        // 20 erros em 15 minutos, em contas diferentes, bloqueiam o IP
        for (int i = 0; i < 20; i++) {
            mvc.perform(doIp(loginDeCliente(String.format("100000000%02d", i), "errada"), "10.0.0.4"))
                .andExpect(status().isUnauthorized());
        }
        mvc.perform(doIp(loginDeCliente("12345678900", SENHA), "10.0.0.4"))
            .andExpect(status().isTooManyRequests());
        // De outro IP, a conta (que não errou) entra
        mvc.perform(doIp(loginDeCliente("12345678900", SENHA), "10.0.0.5"))
            .andExpect(status().isOk());
    }

    @Test
    void rajadaEmParaleloNaoPassaDoLimite() throws Exception {
        for (int i = 0; i < 4; i++) {
            mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.4." + i))
                .andExpect(status().isUnauthorized());
        }
        // 10 logins errados ao mesmo tempo, cada um de um IP: só a 5ª tentativa da conta chega ao BCrypt
        ExecutorService threads = Executors.newFixedThreadPool(10);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Integer>> respostas = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String ip = "10.0.5." + i;
            respostas.add(threads.submit(() -> {
                largada.await();
                return mvc.perform(doIp(loginDeCliente("12345678900", "errada"), ip))
                        .andReturn().getResponse().getStatus();
            }));
        }
        largada.countDown();
        int naoAutorizados = 0;
        int bloqueados = 0;
        for (Future<Integer> resposta : respostas) {
            int status = resposta.get();
            if (status == 401) {
                naoAutorizados++;
            } else if (status == 429) {
                bloqueados++;
            }
        }
        threads.shutdown();
        assertThat(naoAutorizados).isLessThanOrEqualTo(1);
        assertThat(naoAutorizados + bloqueados).isEqualTo(10);
    }

    @Test
    void loginCertoZeraOContadorDaConta() throws Exception {
        for (int i = 0; i < 4; i++) {
            mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.2.1"))
                .andExpect(status().isUnauthorized());
        }
        mvc.perform(doIp(loginDeCliente("12345678900", SENHA), "10.0.2.1"))
            .andExpect(status().isOk());
        // Sem zerar, a conta já estaria com 9 erros e bloqueada
        for (int i = 0; i < 5; i++) {
            mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.2.2"))
                .andExpect(status().isUnauthorized());
        }
        mvc.perform(doIp(loginDeCliente("12345678900", "errada"), "10.0.2.2"))
            .andExpect(status().isTooManyRequests());
    }

    @Test
    void equipeTambemTemLimitePorEmailEmQualquerCaixa() throws Exception {
        for (int i = 0; i < 5; i++) {
            String email = i % 2 == 0 ? "alice@locadora-a.com" : "ALICE@Locadora-A.com";
            mvc.perform(doIp(post("/api/equipe/login").contentType(MediaType.APPLICATION_JSON)
                    .content(loginEquipe(email, "errada")), "10.0.3." + i))
                .andExpect(status().isUnauthorized());
        }
        mvc.perform(doIp(post("/api/equipe/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginEquipe("alice@locadora-a.com", SENHA)), "10.0.3.9"))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.mensagem").value(MUITAS_TENTATIVAS));
    }

    // ===================== E-MAIL DA EQUIPE =====================

    @Test
    void equipeEntraComEmailEmMaiusculas() throws Exception {
        Funcionario atendente = new Funcionario();
        atendente.setNome("Equipe");
        atendente.setEmail("equipe@estrela.com");
        atendente.setPapel(PapelFuncionario.ATENDENTE);
        atendente.setSenha(encoder.encode(SENHA));
        atendente.setLocadora(locadoraA);
        funcionarios.save(atendente);

        mvc.perform(post("/api/equipe/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginEquipe("  Equipe@Estrela.com ", SENHA)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.perfil").value("ATENDENTE"));
    }

    // ===================== TROCA DE SENHA =====================

    @Test
    void tokenAntigoDa401DepoisDaTrocaDeSenhaEONovoVale() throws Exception {
        // O token antigo é de 2 s atrás: o iat tem precisão de segundos
        relogio.deslocar(Duration.ofSeconds(-2));
        String antigo = tokens.gerar(clienteA);
        relogio.voltarAoNormal();
        mvc.perform(get("/api/cliente/perfil").header("Authorization", "Bearer " + antigo))
            .andExpect(status().isOk());

        MvcResult resultado = mvc.perform(put("/api/cliente/perfil").header("Authorization", "Bearer " + antigo)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Ana\",\"celular\":\"31988887777\",\"senhaAtual\":\"segredo123\",\"senhaNova\":\"novaSenha1\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andReturn();
        String novo = JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");

        mvc.perform(get("/api/cliente/perfil").header("Authorization", "Bearer " + antigo))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.mensagem").isNotEmpty());
        mvc.perform(get("/api/cliente/perfil").header("Authorization", "Bearer " + novo))
            .andExpect(status().isOk());
        mvc.perform(post("/api/l/locadora-a/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginCliente("12345678900", "novaSenha1")))
            .andExpect(status().isOk());
    }

    @Test
    void alterarSoOsDadosNaoDerrubaOTokenNemDevolveOutro() throws Exception {
        relogio.deslocar(Duration.ofSeconds(-2));
        String token = tokens.gerar(clienteA);
        relogio.voltarAoNormal();

        mvc.perform(put("/api/cliente/perfil").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Ana Maria\",\"celular\":\"31988887777\",\"senhaNova\":\"\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").doesNotExist());
        mvc.perform(get("/api/cliente/perfil").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }

    // ===================== SENHA DE ATÉ 72 BYTES =====================

    private static final String SENHA_73_BYTES = "é".repeat(36) + "a"; // 37 caracteres, 73 bytes em UTF-8
    private static final String SENHA_72_BYTES = "é".repeat(36);

    @Test
    void cadastroComSenhaDe73BytesDa400() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("52998224725", SENHA_73_BYTES)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha pode ter no máximo 72 caracteres"));
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("52998224725", SENHA_72_BYTES)))
            .andExpect(status().isCreated());
    }

    @Test
    void trocaDeSenhaComSenhaDe73BytesDa400() throws Exception {
        mvc.perform(put("/api/cliente/perfil").header("Authorization", "Bearer " + tokens.gerar(clienteA))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Ana\",\"celular\":\"31988887777\",\"senhaAtual\":\"segredo123\",\"senhaNova\":\"" + SENHA_73_BYTES + "\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha pode ter no máximo 72 caracteres"));
    }

    @Test
    void senhaDeMaisDe72CaracteresTambemDaAMesmaMensagem() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("52998224725", "a".repeat(80))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha pode ter no máximo 72 caracteres"));
    }

    private MockHttpServletRequestBuilder loginDeCliente(String cpf, String senha) {
        return post("/api/l/locadora-a/login").contentType(MediaType.APPLICATION_JSON).content(loginCliente(cpf, senha));
    }

    private static MockHttpServletRequestBuilder doIp(MockHttpServletRequestBuilder requisicao, String ip) {
        return requisicao.with(r -> {
            r.setRemoteAddr(ip);
            return r;
        });
    }

    private static String cadastro(String cpf, String senha) {
        return "{\"nome\":\"Carla\",\"cpf\":\"" + cpf + "\",\"celular\":\"31977776666\",\"senha\":\"" + senha + "\"}";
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

    private Cliente cliente(Locadora locadora, String nome, String cpf) {
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setCpf(cpf);
        c.setCelular("31988887777");
        c.setSenha(encoder.encode(SENHA));
        c.setLocadora(locadora);
        return c;
    }

    private static String loginCliente(String cpf, String senha) {
        return "{\"cpf\":\"" + cpf + "\",\"senha\":\"" + senha + "\"}";
    }

    private static String loginEquipe(String email, String senha) {
        return "{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}";
    }
}

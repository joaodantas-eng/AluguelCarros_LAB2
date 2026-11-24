package br.pucminas.aluguelcarros.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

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
import org.springframework.transaction.annotation.Transactional;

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

    @AfterEach
    void relogioNormal() {
        relogio.voltarAoNormal();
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
        // Ainda não existe controller de pedidos: passar pela segurança dá 404, não 401/403
        mvc.perform(get("/api/cliente/pedidos").header("Authorization", "Bearer " + tokens.gerar(clienteA)))
            .andExpect(status().isNotFound());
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
            .andExpect(status().isNotFound());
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
            .andExpect(status().isNotFound());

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

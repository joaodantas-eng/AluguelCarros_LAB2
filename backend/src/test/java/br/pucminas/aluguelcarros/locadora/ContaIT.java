package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.seguranca.LimiteDeTentativas;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTeste;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTesteConfig;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Minha conta da equipe: dono e atendente veem os próprios dados e trocam a própria senha. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
@Transactional
class ContaIT {

    private static final String SENHA = "segredo123";
    private static final String SENHA_73_BYTES = "é".repeat(36) + "a";
    private static final AtomicInteger PROXIMO_IP = new AtomicInteger(1);

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;
    @Autowired LimiteDeTentativas limite;

    Funcionario dono;
    Funcionario atendente;

    @BeforeEach
    void criarDados() {
        Locadora l = new Locadora();
        l.setNome("Conta A");
        l.setSlug("conta-a");
        l.setCnpj("55555555000155");
        l.setCorPrincipal("#1A5FD0");
        l.setEndereco("Rua Teste, 1");
        l.setTelefone("31999990000");
        l.setWhatsapp("31999990000");
        l = locadoras.save(l);
        dono = funcionarios.save(funcionario(l, "Dona Alice", "alice@conta-a.com", PapelFuncionario.DONO));
        atendente = funcionarios.save(funcionario(l, "Beto", "beto@conta-a.com", PapelFuncionario.ATENDENTE));
    }

    @AfterEach
    void relogioNormal() {
        relogio.voltarAoNormal();
        limite.limpar();
    }

    @Test
    void donoEAtendenteVeemNomeEmailEPapelSemSenha() throws Exception {
        String corpo = mvc.perform(comToken(get("/api/locadora/conta"), tokens.gerar(atendente)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Beto"))
            .andExpect(jsonPath("$.email").value("beto@conta-a.com"))
            .andExpect(jsonPath("$.papel").value("ATENDENTE"))
            .andReturn().getResponse().getContentAsString();
        assertThat(corpo).doesNotContainIgnoringCase("senha");
        mvc.perform(comToken(get("/api/locadora/conta"), tokens.gerar(dono)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.papel").value("DONO"));
    }

    @Test
    void semTokenNaoAcessa() throws Exception {
        mvc.perform(get("/api/locadora/conta")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/locadora/conta/senha").contentType(MediaType.APPLICATION_JSON)
                .content(corpo(SENHA, "novaSenha1")))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void trocaCertaGravaASenhaNovaEMataOTokenAntigo() throws Exception {
        // O token antigo é de 2 s atrás: o iat tem precisão de segundos
        relogio.deslocar(Duration.ofSeconds(-2));
        String antigo = tokens.gerar(atendente);
        relogio.voltarAoNormal();
        mvc.perform(comToken(get("/api/locadora/conta"), antigo)).andExpect(status().isOk());

        String resposta = mvc.perform(comToken(put("/api/locadora/conta/senha"), antigo)
                .content(corpo(SENHA, "novaSenha1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andReturn().getResponse().getContentAsString();
        String novo = JsonPath.read(resposta, "$.token");

        mvc.perform(comToken(get("/api/locadora/conta"), antigo)).andExpect(status().isUnauthorized());
        mvc.perform(comToken(get("/api/locadora/conta"), novo)).andExpect(status().isOk());
        assertThat(encoder.matches("novaSenha1", funcionarios.findById(atendente.getId()).orElseThrow().getSenha())).isTrue();
        mvc.perform(loginEquipe("beto@conta-a.com", "novaSenha1")).andExpect(status().isOk());
        mvc.perform(loginEquipe("beto@conta-a.com", SENHA)).andExpect(status().isUnauthorized());
    }

    @Test
    void donoTambemTrocaAPropriaSenha() throws Exception {
        mvc.perform(comToken(put("/api/locadora/conta/senha"), tokens.gerar(dono)).content(corpo(SENHA, "novaSenha1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty());
        assertThat(encoder.matches("novaSenha1", funcionarios.findById(dono.getId()).orElseThrow().getSenha())).isTrue();
    }

    @Test
    void senhaAtualErradaDa400ENaoTrocaNada() throws Exception {
        String hashAntes = funcionarios.findById(atendente.getId()).orElseThrow().getSenha();
        mvc.perform(comToken(put("/api/locadora/conta/senha"), tokens.gerar(atendente))
                .content(corpo("errada123", "novaSenha1")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Senha atual incorreta"))
            .andExpect(jsonPath("$.token").doesNotExist());
        assertThat(funcionarios.findById(atendente.getId()).orElseThrow().getSenha()).isEqualTo(hashAntes);
    }

    @Test
    void senhaNovaCurtaOuDe73BytesDa400() throws Exception {
        mvc.perform(comToken(put("/api/locadora/conta/senha"), tokens.gerar(atendente)).content(corpo(SENHA, "123")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha precisa ter pelo menos 6 caracteres"));
        mvc.perform(comToken(put("/api/locadora/conta/senha"), tokens.gerar(atendente))
                .content(corpo(SENHA, SENHA_73_BYTES)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha pode ter no máximo 72 caracteres"));
        mvc.perform(comToken(put("/api/locadora/conta/senha"), tokens.gerar(atendente))
                .content(corpo(SENHA, "é".repeat(36))))
            .andExpect(status().isOk());
    }

    @Test
    void senhaNovaIgualAAtualDa400() throws Exception {
        String hashAntes = funcionarios.findById(atendente.getId()).orElseThrow().getSenha();
        mvc.perform(comToken(put("/api/locadora/conta/senha"), tokens.gerar(atendente)).content(corpo(SENHA, SENHA)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha nova precisa ser diferente da atual"));
        assertThat(funcionarios.findById(atendente.getId()).orElseThrow().getSenha()).isEqualTo(hashAntes);
    }

    @Test
    void senhaAtualOuNovaEmBrancoDa400() throws Exception {
        mvc.perform(comToken(put("/api/locadora/conta/senha"), tokens.gerar(atendente))
                .content("{\"senhaAtual\":\"\",\"senhaNova\":\"novaSenha1\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(comToken(put("/api/locadora/conta/senha"), tokens.gerar(atendente))
                .content("{\"senhaAtual\":\"" + SENHA + "\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void cadaUmTrocaSoASuaSenha() throws Exception {
        mvc.perform(comToken(put("/api/locadora/conta/senha"), tokens.gerar(atendente)).content(corpo(SENHA, "novaSenha1")))
            .andExpect(status().isOk());
        assertThat(encoder.matches(SENHA, funcionarios.findById(dono.getId()).orElseThrow().getSenha())).isTrue();
    }

    @Test
    void aSextaSenhaAtualErradaDa429EOLimiteNaoBarraQuemAcertaAntes() throws Exception {
        String token = tokens.gerar(atendente);
        for (int i = 0; i < 5; i++) {
            mvc.perform(comToken(put("/api/locadora/conta/senha"), token).content(corpo("errada123", "novaSenha1")))
                .andExpect(status().isBadRequest());
        }
        // Bloqueado: nem a senha certa passa
        mvc.perform(comToken(put("/api/locadora/conta/senha"), token).content(corpo("errada123", "novaSenha1")))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.mensagem").value("Muitas tentativas. Espere 15 minutos e tente de novo."));
        mvc.perform(comToken(put("/api/locadora/conta/senha"), token).content(corpo(SENHA, "novaSenha1")))
            .andExpect(status().isTooManyRequests());
    }

    @Test
    void trocaQueDaCertoZeraOContador() throws Exception {
        for (int rodada = 0; rodada < 2; rodada++) {
            String token = tokens.gerar(atendente);
            String senhaDaVez = rodada == 0 ? SENHA : "novaSenha1";
            for (int i = 0; i < 4; i++) {
                mvc.perform(comToken(put("/api/locadora/conta/senha"), token).content(corpo("errada123", "outraSenha1")))
                    .andExpect(status().isBadRequest());
            }
            // A senha nova tem de ser diferente da atual, então cada rodada grava uma diferente
            mvc.perform(comToken(put("/api/locadora/conta/senha"), token).content(corpo(senhaDaVez, "novaSenha" + (rodada + 1))))
                .andExpect(status().isOk());
            relogio.deslocar(Duration.ofSeconds(2));
        }
    }

    private static String corpo(String atual, String nova) {
        return "{\"senhaAtual\":\"" + atual + "\",\"senhaNova\":\"" + nova + "\"}";
    }

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private static MockHttpServletRequestBuilder loginEquipe(String email, String senha) {
        String ip = "10.88.0." + PROXIMO_IP.getAndIncrement();
        return post("/api/equipe/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}")
            .with(r -> {
                r.setRemoteAddr(ip);
                return r;
            });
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
}

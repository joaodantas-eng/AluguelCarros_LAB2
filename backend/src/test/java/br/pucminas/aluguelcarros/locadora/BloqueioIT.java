package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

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

import com.jayway.jsonpath.JsonPath;

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.BloqueioRepository;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.RelogioConfig;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTeste;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTesteConfig;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Bloqueio do carro por datas: regra de ocupação na vitrine e no pedido, conflito com aluguéis e isolamento. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class BloqueioIT {

    private static final LocalDateTime AGORA = LocalDateTime.parse("2026-11-24T10:00");
    private static final String OCUPADO_ATE_13 = "Este carro não está livre nessas datas. Livre a partir de 13/12.";
    private static final String COBRE_ALUGUEL =
            "Já existe aluguel nessas datas. Cancele ou mude o pedido antes de bloquear.";

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired BloqueioRepository bloqueios;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;

    Locadora locadoraA;
    Locadora locadoraB;
    Automovel onix;
    Automovel carroDeB;
    Cliente ana;
    String tokenAna;
    String tokenDono;
    String tokenAtendente;
    String tokenDonoB;

    @BeforeEach
    void criarDados() {
        relogio.deslocar(Duration.between(Instant.now(), AGORA.atZone(RelogioConfig.FUSO).toInstant()));
        locadoraA = locadoras.save(locadora("Bloqueio A", "bloqueio-a", "55555555000155"));
        locadoraB = locadoras.save(locadora("Bloqueio B", "bloqueio-b", "66666666000166"));
        onix = automoveis.save(carro(locadoraA, "AAA1A11"));
        carroDeB = automoveis.save(carro(locadoraB, "BBB2B22"));
        ana = clientes.save(cliente(locadoraA));
        tokenAna = tokens.gerar(ana);
        tokenDono = tokens.gerar(funcionario(locadoraA, "dono@bloqueio-a.com", PapelFuncionario.DONO));
        tokenAtendente = tokens.gerar(funcionario(locadoraA, "atendente@bloqueio-a.com", PapelFuncionario.ATENDENTE));
        tokenDonoB = tokens.gerar(funcionario(locadoraB, "dono@bloqueio-b.com", PapelFuncionario.DONO));
    }

    @AfterEach
    void apagarDados() {
        relogio.voltarAoNormal();
        List<Long> minhas = List.of(locadoraA.getId(), locadoraB.getId());
        List<Long> carros = List.of(onix.getId(), carroDeB.getId());
        bloqueios.deleteAll(bloqueios.findAll().stream().filter(b -> carros.contains(b.getAutomovel().getId())).toList());
        pedidos.deleteAll(pedidos.findAll().stream().filter(p -> minhas.contains(p.getLocadora().getId())).toList());
        clientes.deleteAll(clientes.findAll().stream().filter(c -> minhas.contains(c.getLocadora().getId())).toList());
        funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> minhas.contains(f.getLocadora().getId())).toList());
        automoveis.deleteAll(automoveis.findAll().stream().filter(a -> minhas.contains(a.getLocadora().getId())).toList());
        locadoras.deleteAllById(minhas);
    }

    @Test
    void atendenteBloqueiaEOBloqueioApareceNaLista() throws Exception {
        mvc.perform(comToken(post(rota(onix)), tokenAtendente)
                .content(bloqueio("2026-12-10T00:00", "2026-12-13T00:00", "  Revisão  ")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.inicio").value("2026-12-10T00:00:00"))
            .andExpect(jsonPath("$.fim").value("2026-12-13T00:00:00"))
            .andExpect(jsonPath("$.motivo").value("Revisão"));

        mvc.perform(comToken(get(rota(onix)), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].motivo").value("Revisão"));
    }

    @Test
    void listaSoBloqueiosQueAindaNaoTerminaram() throws Exception {
        criar("2026-11-20T00:00", "2026-11-23T00:00", "Já passou");
        criar("2026-12-20T00:00", "2026-12-22T00:00", "Funilaria");
        criar("2026-12-01T00:00", "2026-12-03T00:00", "Revisão");

        mvc.perform(comToken(get(rota(onix)), tokenDono))
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].motivo").value("Revisão"))
            .andExpect(jsonPath("$[1].motivo").value("Funilaria"));
    }

    @Test
    void bloqueioSobrePedidoAtivoDa400() throws Exception {
        for (StatusPedido ativo : List.of(StatusPedido.EM_ANALISE, StatusPedido.APROVADO, StatusPedido.RETIRADO)) {
            PedidoAluguel p = pedido(ativo, "2026-12-11T09:00", "2026-12-12T09:00");
            mvc.perform(comToken(post(rota(onix)), tokenDono)
                    .content(bloqueio("2026-12-10T00:00", "2026-12-13T00:00", "Revisão")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(COBRE_ALUGUEL));
            pedidos.delete(p);
        }
        assertThat(bloqueios.findAll().stream().filter(b -> b.getAutomovel().getId().equals(onix.getId()))).isEmpty();
    }

    @Test
    void pedidoCanceladoOuReprovadoNaoImpedeOBloqueio() throws Exception {
        pedido(StatusPedido.CANCELADO, "2026-12-11T09:00", "2026-12-12T09:00");
        pedido(StatusPedido.REPROVADO, "2026-12-11T09:00", "2026-12-12T09:00");
        mvc.perform(comToken(post(rota(onix)), tokenDono)
                .content(bloqueio("2026-12-10T00:00", "2026-12-13T00:00", "Revisão")))
            .andExpect(status().isCreated());
    }

    @Test
    void fimAntesDoInicioOuMotivoForaDoTamanhoDa400() throws Exception {
        mvc.perform(comToken(post(rota(onix)), tokenDono)
                .content(bloqueio("2026-12-13T00:00", "2026-12-13T00:00", "Revisão")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A data final precisa ser depois da inicial"));
        mvc.perform(comToken(post(rota(onix)), tokenDono)
                .content(bloqueio("2026-12-10T00:00", "2026-12-13T00:00", "  ab ")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O motivo precisa ter de 3 a 80 caracteres"));
        mvc.perform(comToken(post(rota(onix)), tokenDono)
                .content(bloqueio("2026-12-10T00:00", "2026-12-13T00:00", "x".repeat(81))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O motivo precisa ter de 3 a 80 caracteres"));
        mvc.perform(comToken(post(rota(onix)), tokenDono).content("{\"motivo\":\"Revisão\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void vitrineMostraOcupadoNasDatasDoBloqueio() throws Exception {
        criar("2026-12-10T00:00", "2026-12-13T00:00", "Revisão");

        mvc.perform(get("/api/l/bloqueio-a/automoveis")
                .param("retirada", "2026-12-11T09:00").param("devolucao", "2026-12-12T09:00"))
            .andExpect(jsonPath("$[0].livre").value(false))
            .andExpect(jsonPath("$[0].livreAPartirDe").value("2026-12-13"));
        mvc.perform(get("/api/l/bloqueio-a/automoveis/" + onix.getId())
                .param("retirada", "2026-12-11T09:00").param("devolucao", "2026-12-12T09:00"))
            .andExpect(jsonPath("$.livre").value(false))
            .andExpect(jsonPath("$.livreAPartirDe").value("2026-12-13"));
        mvc.perform(get("/api/l/bloqueio-a/resumo")
                .param("retirada", "2026-12-11T09:00").param("devolucao", "2026-12-12T09:00"))
            .andExpect(jsonPath("$.todos.livres").value(0));
        // Fora das datas, livre
        mvc.perform(get("/api/l/bloqueio-a/automoveis")
                .param("retirada", "2026-12-14T09:00").param("devolucao", "2026-12-15T09:00"))
            .andExpect(jsonPath("$[0].livre").value(true));
    }

    @Test
    void pedidoNasDatasDoBloqueioERecusado() throws Exception {
        criar("2026-12-10T00:00", "2026-12-13T00:00", "Revisão");

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedidoJson("2026-12-12T09:00", "2026-12-14T09:00")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(OCUPADO_ATE_13));
    }

    @Test
    void depoisDoBloqueioNaoHaIntervaloEntreAlugueis() throws Exception {
        // A locadora tem 2 dias de intervalo depois de um aluguel; depois de um bloqueio, não
        criar("2026-12-10T00:00", "2026-12-13T00:00", "Revisão");

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedidoJson("2026-12-13T09:00", "2026-12-14T09:00")))
            .andExpect(status().isCreated());
    }

    @Test
    void tirarOBloqueioLibera() throws Exception {
        Long id = criar("2026-12-10T00:00", "2026-12-13T00:00", "Revisão");

        mvc.perform(comToken(delete(rota(onix) + "/" + id), tokenAtendente))
            .andExpect(status().isNoContent());

        mvc.perform(comToken(get(rota(onix)), tokenDono)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/l/bloqueio-a/automoveis")
                .param("retirada", "2026-12-11T09:00").param("devolucao", "2026-12-12T09:00"))
            .andExpect(jsonPath("$[0].livre").value(true));
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedidoJson("2026-12-11T09:00", "2026-12-12T09:00")))
            .andExpect(status().isCreated());
    }

    @Test
    void outraLocadoraNaoVeNemMexeNosBloqueios() throws Exception {
        Long id = criar("2026-12-10T00:00", "2026-12-13T00:00", "Revisão");

        mvc.perform(comToken(get(rota(onix)), tokenDonoB)).andExpect(status().isNotFound());
        mvc.perform(comToken(post(rota(onix)), tokenDonoB)
                .content(bloqueio("2026-12-20T00:00", "2026-12-21T00:00", "Revisão")))
            .andExpect(status().isNotFound());
        // Corpo inválido num carro de outra locadora também é 404 (o carro é conferido antes do corpo)
        mvc.perform(comToken(post(rota(onix)), tokenDonoB).content("{\"motivo\":\"Revisão\"}"))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(post(rota(onix)), tokenDonoB)
                .content(bloqueio("2026-12-13T00:00", "2026-12-13T00:00", "ab")))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(delete(rota(onix) + "/" + id), tokenDonoB)).andExpect(status().isNotFound());
        // O id do bloqueio com o carro de B na rota também não serve
        mvc.perform(comToken(delete(rota(carroDeB) + "/" + id), tokenDonoB)).andExpect(status().isNotFound());

        assertThat(bloqueios.findById(id)).isPresent();
        // O bloqueio de A não ocupa o carro de B
        mvc.perform(get("/api/l/bloqueio-b/automoveis")
                .param("retirada", "2026-12-11T09:00").param("devolucao", "2026-12-12T09:00"))
            .andExpect(jsonPath("$[0].livre").value(true));
    }

    @Test
    void clienteNaoBloqueia() throws Exception {
        mvc.perform(comToken(post(rota(onix)), tokenAna)
                .content(bloqueio("2026-12-10T00:00", "2026-12-13T00:00", "Revisão")))
            .andExpect(status().isForbidden());
    }

    @Test
    void excluirCarroSemPedidosLevaOsBloqueios() throws Exception {
        Long id = criar("2026-12-10T00:00", "2026-12-13T00:00", "Revisão");

        mvc.perform(comToken(delete("/api/locadora/automoveis/" + onix.getId()), tokenDono))
            .andExpect(status().isNoContent());
        assertThat(bloqueios.findById(id)).isEmpty();
    }

    // ---------- apoio ----------

    private Long criar(String inicio, String fim, String motivo) throws Exception {
        String resposta = mvc.perform(comToken(post(rota(onix)), tokenDono).content(bloqueio(inicio, fim, motivo)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private static String rota(Automovel carro) {
        return "/api/locadora/automoveis/" + carro.getId() + "/bloqueios";
    }

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private static String bloqueio(String inicio, String fim, String motivo) {
        return "{\"inicio\":\"" + inicio + "\",\"fim\":\"" + fim + "\",\"motivo\":\"" + motivo + "\"}";
    }

    private String pedidoJson(String retirada, String devolucao) {
        return "{\"automovelId\":" + onix.getId() + ",\"retirada\":\"" + retirada + "\",\"devolucao\":\"" + devolucao
                + "\"}";
    }

    private PedidoAluguel pedido(StatusPedido status, String retirada, String devolucao) {
        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(locadoraA);
        p.setCliente(ana);
        p.setAutomovel(onix);
        p.setRetirada(LocalDateTime.parse(retirada));
        p.setDevolucao(LocalDateTime.parse(devolucao));
        p.setCriadoEm(AGORA);
        p.setStatus(status);
        p.setValorDiaria(onix.getValorDiaria());
        p.setQuantidadeDiarias(1);
        p.setValorTotal(onix.getValorDiaria());
        return pedidos.save(p);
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

    private Cliente cliente(Locadora locadora) {
        Cliente c = new Cliente();
        c.setNome("Ana");
        c.setCpf("12345678900");
        c.setCelular("31988887777");
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(locadora);
        return c;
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
        l.setIntervaloEntreAlugueisDias(2);
        return l;
    }

    private static Automovel carro(Locadora locadora, String placa) {
        Automovel a = new Automovel();
        a.setLocadora(locadora);
        a.setMarca("Chevrolet");
        a.setModelo("Onix");
        a.setAno(2024);
        a.setCor("Branco");
        a.setPlaca(placa);
        a.setNumeroFrota(1);
        a.setCategoria(Categoria.HATCH);
        a.setCambio(Cambio.MANUAL);
        a.setLugares(5);
        a.setMalas(2);
        a.setValorDiaria(new BigDecimal("219.00"));
        a.setAtivo(true);
        a.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH));
        return a;
    }
}

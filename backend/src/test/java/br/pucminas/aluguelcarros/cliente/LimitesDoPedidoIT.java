package br.pucminas.aluguelcarros.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.jayway.jsonpath.JsonPath;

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

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.RelogioConfig;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTeste;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTesteConfig;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Limites do pedido do cliente: diárias, antecedência, pedidos em análise e valor acima do que o banco guarda. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class LimitesDoPedidoIT {

    // "Agora" fixo dos testes: 24/11/2026 10:00 em São Paulo
    private static final LocalDateTime AGORA = LocalDateTime.parse("2026-11-24T10:00");

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired PedidoRepository pedidos;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;

    Locadora locadora;
    Automovel onix;
    Cliente ana;
    String tokenAna;

    @BeforeEach
    void criarDados() {
        Instant agora = AGORA.atZone(RelogioConfig.FUSO).toInstant();
        relogio.deslocar(Duration.between(Instant.now(), agora));

        locadora = locadoras.save(umaLocadora());
        onix = automoveis.save(umCarro(locadora, "219.00", "LIM1A11"));
        // CPF de teste do cadastro, com dígito verificador válido
        ana = clientes.save(umCliente(locadora, "Ana", "71460238001"));
        tokenAna = tokens.gerar(ana);
    }

    @AfterEach
    void apagarDados() {
        relogio.voltarAoNormal();
        pedidos.deleteAll(pedidos.findAll().stream().filter(p -> p.getLocadora().getId().equals(locadora.getId())).toList());
        clientes.deleteAll(clientes.findAll().stream().filter(c -> c.getLocadora().getId().equals(locadora.getId())).toList());
        automoveis.deleteAll(automoveis.findAll().stream().filter(a -> a.getLocadora().getId().equals(locadora.getId())).toList());
        locadoras.deleteById(locadora.getId());
    }

    @Test
    void noventaDiariasPassamENoventaEUmaNao() throws Exception {
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido("2026-12-01T09:00", "2027-03-01T09:00")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.quantidadeDiarias").value(90));

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido("2027-04-01T09:00", "2027-07-01T09:00")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(
                "O aluguel pode ter no máximo 90 diárias. Para períodos maiores, fale com a locadora."));
    }

    @Test
    void retiradaAMaisDeUmAnoRecusa() throws Exception {
        // 24/11/2027 10:00 é exatamente 365 dias à frente: passa; 25/11 às 10:00 (366): não
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido("2027-11-24T10:00", "2027-11-26T10:00")))
            .andExpect(status().isCreated());
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido("2027-11-25T10:00", "2027-11-27T10:00")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A retirada pode ser marcada até 1 ano à frente."));
    }

    @Test
    void quartoPedidoEmAnaliseRecusaMasEditarUmDosTresPassa() throws Exception {
        long primeiro = criarEmAnalise("2026-12-01T09:00", "2026-12-03T09:00");
        criarEmAnalise("2026-12-10T09:00", "2026-12-12T09:00");
        criarEmAnalise("2026-12-20T09:00", "2026-12-22T09:00");

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido("2027-01-10T09:00", "2027-01-12T09:00")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(
                "Você já tem 3 pedidos esperando resposta nesta locadora. Aguarde a resposta antes de fazer outro."));

        // Mudar as datas de um pedido que já está em análise não é um 4º pedido
        mvc.perform(comToken(put("/api/cliente/pedidos/" + primeiro), tokenAna)
                .content(pedido("2026-12-05T09:00", "2026-12-07T09:00")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("EM_ANALISE"));
    }

    @Test
    void doisPedidosAoMesmoTempoComDoisEmAnaliseSoUmPassa() throws Exception {
        criarEmAnalise("2026-12-01T09:00", "2026-12-03T09:00");
        criarEmAnalise("2026-12-10T09:00", "2026-12-12T09:00");

        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<String>> respostas = new ArrayList<>();
            for (String[] datas : new String[][] {{"2027-01-10T09:00", "2027-01-12T09:00"},
                    {"2027-02-10T09:00", "2027-02-12T09:00"}}) {
                respostas.add(pool.submit(() -> {
                    largada.await();
                    var r = mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                            .content(pedido(datas[0], datas[1]))).andReturn().getResponse();
                    // O 400 tem de ser o do limite, não outro motivo
                    return r.getStatus() == 400 && r.getContentAsString(java.nio.charset.StandardCharsets.UTF_8)
                            .contains("pedidos esperando resposta") ? "limite" : String.valueOf(r.getStatus());
                }));
            }
            largada.countDown();
            List<String> codigos = new ArrayList<>();
            for (Future<String> resposta : respostas) {
                codigos.add(resposta.get(30, TimeUnit.SECONDS));
            }
            assertThat(codigos).containsExactlyInAnyOrder("201", "limite");
        } finally {
            pool.shutdownNow();
        }
        assertThat(pedidos.countByClienteIdAndStatus(ana.getId(), StatusPedido.EM_ANALISE)).isEqualTo(3);
    }

    @Test
    void pedidoCanceladoLiberaUmLugarNoLimite() throws Exception {
        long primeiro = criarEmAnalise("2026-12-01T09:00", "2026-12-03T09:00");
        criarEmAnalise("2026-12-10T09:00", "2026-12-12T09:00");
        criarEmAnalise("2026-12-20T09:00", "2026-12-22T09:00");
        var pedido = pedidos.findById(primeiro).orElseThrow();
        pedido.setStatus(StatusPedido.REPROVADO);
        pedidos.save(pedido);

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido("2027-01-10T09:00", "2027-01-12T09:00")))
            .andExpect(status().isCreated());
    }

    @Test
    void totalAcimaDoLimiteDoBancoDa400EmVezDe500() throws Exception {
        onix.setValorDiaria(new BigDecimal("99999999.99"));
        automoveis.save(onix);

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido("2026-12-01T09:00", "2026-12-04T09:00")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(
                "O valor passou do limite que o sistema aceita. Confira as datas e os valores."));
    }

    private long criarEmAnalise(String retirada, String devolucao) throws Exception {
        String corpo = mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna).content(pedido(retirada, devolucao)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("EM_ANALISE"))
            .andReturn().getResponse().getContentAsString();
        assertThat(pedidos.count()).isGreaterThan(0);
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private String pedido(String retirada, String devolucao) {
        return "{\"automovelId\":" + onix.getId() + ",\"retirada\":\"" + retirada + "\",\"devolucao\":\"" + devolucao
                + "\"}";
    }

    private Cliente umCliente(Locadora l, String nome, String cpf) {
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setCpf(cpf);
        c.setCelular("31988887777");
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(l);
        return c;
    }

    private static Locadora umaLocadora() {
        Locadora l = new Locadora();
        l.setNome("Limites");
        l.setSlug("limites-pedido");
        l.setCnpj("55555555000155");
        l.setCorPrincipal("#1A5FD0");
        l.setEndereco("Rua Teste, 1");
        l.setTelefone("31999990000");
        l.setWhatsapp("31999990000");
        l.setIntervaloEntreAlugueisDias(2);
        return l;
    }

    private static Automovel umCarro(Locadora l, String diaria, String placa) {
        Automovel a = new Automovel();
        a.setLocadora(l);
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
        a.setValorDiaria(new BigDecimal(diaria));
        a.setAtivo(true);
        a.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH));
        return a;
    }
}

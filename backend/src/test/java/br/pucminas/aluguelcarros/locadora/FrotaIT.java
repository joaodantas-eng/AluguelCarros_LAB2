package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.RelogioConfig;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTeste;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTesteConfig;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Área da locadora: frota, clientes e configurações, com permissões DONO x ATENDENTE e isolamento. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class FrotaIT {

    private static final LocalDateTime AGORA = LocalDateTime.parse("2026-11-24T10:00");

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;

    Locadora locadoraA;
    Locadora locadoraB;
    Automovel onix;
    Automovel carroDeB;
    Cliente ana;
    Cliente clienteDeB;
    String tokenDono;
    String tokenAtendente;
    String tokenDonoB;

    @BeforeEach
    void criarDados() {
        Instant agora = AGORA.atZone(RelogioConfig.FUSO).toInstant();
        relogio.deslocar(Duration.between(Instant.now(), agora));

        locadoraA = locadoras.save(locadora("Frota A", "frota-a", "55555555000155"));
        locadoraB = locadoras.save(locadora("Frota B", "frota-b", "66666666000166"));
        onix = automoveis.save(carro(locadoraA, 1, "Onix", "219.00", "AAA1A11"));
        carroDeB = automoveis.save(carro(locadoraB, 1, "Argo", "199.00", "BBB2B22"));
        ana = clientes.save(cliente(locadoraA, "Ana", "12345678900"));
        clienteDeB = clientes.save(cliente(locadoraB, "Bruno", "98765432100"));
        tokenDono = tokens.gerar(funcionario(locadoraA, "dono@frota-a.com", PapelFuncionario.DONO));
        tokenAtendente = tokens.gerar(funcionario(locadoraA, "atendente@frota-a.com", PapelFuncionario.ATENDENTE));
        tokenDonoB = tokens.gerar(funcionario(locadoraB, "dono@frota-b.com", PapelFuncionario.DONO));
    }

    @AfterEach
    void apagarDados() {
        relogio.voltarAoNormal();
        List<Long> minhas = List.of(locadoraA.getId(), locadoraB.getId());
        pedidos.deleteAll(pedidos.findAll().stream().filter(p -> minhas.contains(p.getLocadora().getId())).toList());
        clientes.deleteAll(clientes.findAll().stream().filter(c -> minhas.contains(c.getLocadora().getId())).toList());
        funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> minhas.contains(f.getLocadora().getId())).toList());
        automoveis.deleteAll(automoveis.findAll().stream().filter(a -> minhas.contains(a.getLocadora().getId())).toList());
        locadoras.deleteAllById(minhas);
    }

    @Test
    void cadastraCarroComDocumentos() throws Exception {
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJson("abc-1d23", 7, "300.00", "[\"CNH\",\"CAUCAO\"]", "caução de R$ 500")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.placa").value("ABC1D23"))
            .andExpect(jsonPath("$.numeroFrota").value(7))
            .andExpect(jsonPath("$.ativo").value(true))
            .andExpect(jsonPath("$.valorDiaria").value(300.00))
            .andExpect(jsonPath("$.documentosExigidos.length()").value(2))
            .andExpect(jsonPath("$.observacaoDocumentos").value("caução de R$ 500"));

        Automovel salvo = automoveis.findByLocadoraId(locadoraA.getId(), org.springframework.data.domain.Pageable.unpaged())
                .stream().filter(a -> a.getNumeroFrota() == 7).findFirst().orElseThrow();
        assertThat(salvo.getPlaca()).isEqualTo("ABC1D23");
        assertThat(salvo.getDocumentosExigidos()).containsExactlyInAnyOrder(DocumentoExigido.CNH, DocumentoExigido.CAUCAO);
    }

    @Test
    void atendenteCadastraCarro() throws Exception {
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenAtendente)
                .content(carroJson("CCC3C33", 8, "150.00", "[]", null)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.valorDiaria").value(150.00));
    }

    @Test
    void placaRepetidaNaMesmaLocadoraRecusa() throws Exception {
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJson("aaa 1a11", 9, "300.00", "[]", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Já existe um carro com esta placa"));
    }

    @Test
    void numeroDeFrotaRepetidoRecusa() throws Exception {
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJson("DDD4D44", 1, "300.00", "[]", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Já existe um carro com este número de frota"));
    }

    @Test
    void mesmaPlacaEmOutraLocadoraPode() throws Exception {
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDonoB)
                .content(carroJson("AAA1A11", 2, "300.00", "[]", null)))
            .andExpect(status().isCreated());
    }

    @Test
    void validaCamposDoCarro() throws Exception {
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJson("EEE5E55", 10, "0", "[]", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.startsWith("valorDiaria: ")));
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJson("EEE5E55", 10, "100.555", "[]", null)))
            .andExpect(status().isBadRequest());
        // ano máximo = ano do relógio + 1 = 2027
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJson("EEE5E55", 10, "100.00", "[]", null).replace("\"ano\":2024", "\"ano\":2028")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("ano: Informe um ano entre 1990 e 2027"));
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJson("EEE5E55", 10, "100.00", "[]", null).replace("\"ano\":2024", "\"ano\":2027")))
            .andExpect(status().isCreated());
    }

    @Test
    void placaLongaDemaisRecusaComMensagemCerta() throws Exception {
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJson("ABCDEFGHIJK", 10, "100.00", "[]", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("placa: A placa pode ter no máximo 10 caracteres"));
    }

    @Test
    void configuracaoComNomeLongoDemaisRecusa() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("N".repeat(256), "VERDE", "3133334444", "31988887777", 3)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("nome: O nome pode ter no máximo 255 caracteres"));
    }

    @Test
    void atendenteNaoMudaDiaria() throws Exception {
        mvc.perform(comToken(put("/api/locadora/automoveis/" + onix.getId()), tokenAtendente)
                .content(carroJson("AAA1A11", 1, "250.00", "[\"CNH\"]", null)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.mensagem").value("Só o dono pode mudar o valor da diária"));

        assertThat(automoveis.findById(onix.getId()).orElseThrow().getValorDiaria()).isEqualByComparingTo("219.00");
    }

    @Test
    void atendenteEditaOutrosCampos() throws Exception {
        // mesma diária com outra escala (219 == 219.00) não conta como mudança
        mvc.perform(comToken(put("/api/locadora/automoveis/" + onix.getId()), tokenAtendente)
                .content(carroJson("AAA1A11", 1, "219", "[\"CNH\"]", null).replace("\"cor\":\"Branco\"", "\"cor\":\"Preto\"")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cor").value("Preto"))
            .andExpect(jsonPath("$.valorDiaria").value(219.00));
    }

    @Test
    void donoMudaDiaria() throws Exception {
        mvc.perform(comToken(put("/api/locadora/automoveis/" + onix.getId()), tokenDono)
                .content(carroJson("AAA1A11", 1, "250.00", "[\"CNH\"]", null)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valorDiaria").value(250.00));
    }

    @Test
    void editarNaoColideComOProprioCarroMasColideComOutro() throws Exception {
        automoveis.save(carro(locadoraA, 2, "Gol", "120.00", "GGG7G77"));
        mvc.perform(comToken(put("/api/locadora/automoveis/" + onix.getId()), tokenDono)
                .content(carroJson("GGG7G77", 1, "219.00", "[]", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Já existe um carro com esta placa"));
    }

    @Test
    void listaEBuscaCarrosDaPropriaLocadora() throws Exception {
        mvc.perform(comToken(get("/api/locadora/automoveis?page=0&size=10"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].placa").value("AAA1A11"))
            .andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(comToken(get("/api/locadora/automoveis/" + onix.getId()), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.modelo").value("Onix"));
    }

    @Test
    void excluirCarroSemPedidoApaga() throws Exception {
        mvc.perform(comToken(delete("/api/locadora/automoveis/" + onix.getId()), tokenDono))
            .andExpect(status().isNoContent());
        assertThat(automoveis.findById(onix.getId())).isEmpty();
    }

    @Test
    void excluirCarroComPedidoDesativa() throws Exception {
        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(locadoraA);
        p.setCliente(ana);
        p.setAutomovel(onix);
        p.setRetirada(AGORA.plusDays(10));
        p.setDevolucao(AGORA.plusDays(12));
        p.setCriadoEm(AGORA);
        p.setValorDiaria(onix.getValorDiaria());
        p.setQuantidadeDiarias(2);
        p.setValorTotal(new BigDecimal("438.00"));
        pedidos.save(p);

        mvc.perform(comToken(delete("/api/locadora/automoveis/" + onix.getId()), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(onix.getId()))
            .andExpect(jsonPath("$.ativo").value(false));
        assertThat(automoveis.findById(onix.getId()).orElseThrow().isAtivo()).isFalse();
    }

    @Test
    void desativarCancelaPedidosAbertos() throws Exception {
        PedidoAluguel emAnalise = pedidoDe(onix, StatusPedido.EM_ANALISE, 10);
        PedidoAluguel aprovado = pedidoDe(onix, StatusPedido.APROVADO, 20);
        PedidoAluguel devolvido = pedidoDe(onix, StatusPedido.DEVOLVIDO, -10);

        mvc.perform(comToken(delete("/api/locadora/automoveis/" + onix.getId()), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ativo").value(false));

        for (PedidoAluguel p : List.of(emAnalise, aprovado)) {
            PedidoAluguel atual = pedidos.findById(p.getId()).orElseThrow();
            assertThat(atual.getStatus()).isEqualTo(StatusPedido.CANCELADO);
            assertThat(atual.getParecer()).isEqualTo("Carro retirado da frota");
        }
        PedidoAluguel intacto = pedidos.findById(devolvido.getId()).orElseThrow();
        assertThat(intacto.getStatus()).isEqualTo(StatusPedido.DEVOLVIDO);
        assertThat(intacto.getParecer()).isNull();
    }

    @Test
    void donoReativaCarro() throws Exception {
        pedidoDe(onix, StatusPedido.DEVOLVIDO, -10);
        onix.setAtivo(false);
        automoveis.save(onix);

        mvc.perform(comToken(post("/api/locadora/automoveis/" + onix.getId() + "/reativar"), tokenAtendente))
            .andExpect(status().isForbidden());

        mvc.perform(comToken(post("/api/locadora/automoveis/" + onix.getId() + "/reativar"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(onix.getId()))
            .andExpect(jsonPath("$.ativo").value(true));
        assertThat(automoveis.findById(onix.getId()).orElseThrow().isAtivo()).isTrue();

        mvc.perform(comToken(post("/api/locadora/automoveis/" + onix.getId() + "/reativar"), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Este carro já está ativo"));
    }

    @Test
    void reativarCarroDeOutraLocadoraDa404() throws Exception {
        carroDeB.setAtivo(false);
        automoveis.save(carroDeB);

        mvc.perform(comToken(post("/api/locadora/automoveis/" + carroDeB.getId() + "/reativar"), tokenDono))
            .andExpect(status().isNotFound());
    }

    @Test
    void itensIncluidosValidados() throws Exception {
        String onze = String.join(",", java.util.Collections.nCopies(11, "\"Item\""));
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJsonComExtras("ABC1D23", 7, "[" + onze + "]", null, false, false)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Inclua no máximo 10 itens"));

        String longo = "\"" + "x".repeat(61) + "\"";
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJsonComExtras("ABC1D23", 7, "[" + longo + "]", null, false, false)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Cada item pode ter no máximo 60 caracteres"));

        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJsonComExtras("ABC1D23", 7, "[\"  Seguro básico \",\"\"]", null, false, false)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.itensIncluidos.length()").value(1))
            .andExpect(jsonPath("$.itensIncluidos[0]").value("Seguro básico"));
    }

    @Test
    void caucaoEArCondicionadoVoltamNaResposta() throws Exception {
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJsonComExtras("ABC1D23", 7, "[\"Seguro\",\"GPS\"]", "500.00", true, true)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.caucao").value(500.00))
            .andExpect(jsonPath("$.arCondicionado").value(true))
            .andExpect(jsonPath("$.aprovacaoPropria").value(true))
            .andExpect(jsonPath("$.itensIncluidos[0]").value("Seguro"))
            .andExpect(jsonPath("$.itensIncluidos[1]").value("GPS"));
    }

    @Test
    void caucaoNegativaDa400() throws Exception {
        mvc.perform(comToken(post("/api/locadora/automoveis"), tokenDono)
                .content(carroJsonComExtras("ABC1D23", 7, "[]", "-1", false, false)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void isolamento() throws Exception {
        mvc.perform(comToken(get("/api/locadora/automoveis/" + carroDeB.getId()), tokenDono))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(put("/api/locadora/automoveis/" + carroDeB.getId()), tokenDono)
                .content(carroJson("ZZZ9Z99", 3, "100.00", "[]", null)))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(delete("/api/locadora/automoveis/" + carroDeB.getId()), tokenDono))
            .andExpect(status().isNotFound());
        assertThat(automoveis.findById(carroDeB.getId())).isPresent();

        mvc.perform(comToken(get("/api/locadora/clientes?page=0&size=10"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].nome").value("Ana"))
            .andExpect(jsonPath("$.content[0].cpf").value("12345678900"))
            .andExpect(jsonPath("$.content[0].celular").value("31988887777"))
            .andExpect(jsonPath("$.content[0].quantidadePedidos").value(0));
    }

    @Test
    void clienteNaoAcessaAreaDaLocadora() throws Exception {
        mvc.perform(comToken(get("/api/locadora/automoveis"), tokens.gerar(ana)))
            .andExpect(status().isForbidden());
    }

    @Test
    void leConfiguracoes() throws Exception {
        mvc.perform(comToken(get("/api/locadora/configuracoes"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Frota A"))
            .andExpect(jsonPath("$.slug").value("frota-a"))
            .andExpect(jsonPath("$.cnpj").value("55555555000155"))
            .andExpect(jsonPath("$.corPrincipal").value("#1A5FD0"))
            .andExpect(jsonPath("$.intervaloEntreAlugueisDias").value(2));
    }

    @Test
    void donoAlteraConfiguracoes() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("Nova Frota", "VERDE", "(31) 3333-4444", "(31) 98888-7777", 3)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Nova Frota"))
            .andExpect(jsonPath("$.cor").value("VERDE"))
            .andExpect(jsonPath("$.corPrincipal").value("#1B7A3E"))
            .andExpect(jsonPath("$.telefone").value("3133334444"))
            .andExpect(jsonPath("$.whatsapp").value("31988887777"))
            .andExpect(jsonPath("$.intervaloEntreAlugueisDias").value(3))
            .andExpect(jsonPath("$.slug").value("frota-a"))
            .andExpect(jsonPath("$.cnpj").value("55555555000155"));

        Locadora salva = locadoras.findById(locadoraA.getId()).orElseThrow();
        assertThat(salva.getNome()).isEqualTo("Nova Frota");
        assertThat(salva.getSlug()).isEqualTo("frota-a");
    }

    @Test
    void atendenteNaoMudaConfiguracoes() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenAtendente)
                .content(configJson("Nova Frota", "VERDE", "3133334444", "31988887777", 3)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.mensagem").value("Você não tem permissão para esta ação"));
        assertThat(locadoras.findById(locadoraA.getId()).orElseThrow().getNome()).isEqualTo("Frota A");
    }

    @Test
    void corInvalidaRecusa() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("Nova Frota", "ROSA", "3133334444", "31988887777", 3)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Escolha uma das cores da lista"));
    }

    @Test
    void intervaloForaDaFaixaRecusa() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("Nova Frota", "VERDE", "3133334444", "31988887777", 31)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.startsWith("intervaloEntreAlugueisDias: ")));
    }

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private static String carroJson(String placa, int frota, String diaria, String documentos, String observacao) {
        return "{\"marca\":\"Chevrolet\",\"modelo\":\"Onix\",\"ano\":2024,\"cor\":\"Branco\",\"placa\":\"" + placa
                + "\",\"numeroFrota\":" + frota + ",\"categoria\":\"HATCH\",\"cambio\":\"MANUAL\",\"lugares\":5,"
                + "\"malas\":2,\"valorDiaria\":" + diaria + ",\"documentosExigidos\":" + documentos
                + (observacao == null ? "" : ",\"observacaoDocumentos\":\"" + observacao + "\"") + "}";
    }

    private PedidoAluguel pedidoDe(Automovel carro, StatusPedido status, int diasAFrente) {
        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(carro.getLocadora());
        p.setCliente(ana);
        p.setAutomovel(carro);
        p.setRetirada(AGORA.plusDays(diasAFrente));
        p.setDevolucao(AGORA.plusDays(diasAFrente + 2));
        p.setCriadoEm(AGORA);
        p.setStatus(status);
        p.setValorDiaria(carro.getValorDiaria());
        p.setQuantidadeDiarias(2);
        p.setValorTotal(new BigDecimal("438.00"));
        return pedidos.save(p);
    }

    private static String carroJsonComExtras(String placa, int frota, String itens, String caucao,
            boolean arCondicionado, boolean aprovacaoPropria) {
        return "{\"marca\":\"Chevrolet\",\"modelo\":\"Onix\",\"ano\":2024,\"cor\":\"Branco\",\"placa\":\"" + placa
                + "\",\"numeroFrota\":" + frota + ",\"categoria\":\"HATCH\",\"cambio\":\"MANUAL\",\"lugares\":5,"
                + "\"malas\":2,\"valorDiaria\":300.00,\"documentosExigidos\":[],\"itensIncluidos\":" + itens
                + (caucao == null ? "" : ",\"caucao\":" + caucao)
                + ",\"arCondicionado\":" + arCondicionado + ",\"aprovacaoPropria\":" + aprovacaoPropria + "}";
    }

    private static String configJson(String nome, String cor, String telefone, String whatsapp, int intervalo) {
        return "{\"nome\":\"" + nome + "\",\"cor\":\"" + cor + "\",\"modoAprovacao\":\"POR_PEDIDO\","
                + "\"endereco\":\"Rua Nova, 10\",\"telefone\":\"" + telefone + "\",\"whatsapp\":\"" + whatsapp
                + "\",\"intervaloEntreAlugueisDias\":" + intervalo + "}";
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

    private Cliente cliente(Locadora locadora, String nome, String cpf) {
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setCpf(cpf);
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

    private static Automovel carro(Locadora locadora, int frota, String modelo, String diaria, String placa) {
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
        a.setValorDiaria(new BigDecimal(diaria));
        a.setAtivo(true);
        a.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH));
        return a;
    }
}

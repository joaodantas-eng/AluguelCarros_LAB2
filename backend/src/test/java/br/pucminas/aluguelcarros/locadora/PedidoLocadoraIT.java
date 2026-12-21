package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.orm.ObjectOptimisticLockingFailureException;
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
import br.pucminas.aluguelcarros.model.RegraCombustivel;
import br.pucminas.aluguelcarros.model.SituacaoCliente;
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

/** Fluxo da equipe sobre os pedidos: listar, avaliar, retirada, devolução e cancelamento. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class PedidoLocadoraIT {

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
    Cliente bruno;
    Cliente clienteDeB;
    Funcionario atendente;
    String tokenAtendente;
    String tokenDonoB;

    @BeforeEach
    void criarDados() {
        definirAgora(AGORA);
        locadoraA = locadoras.save(locadora("Ped Loc A", "ped-loc-a", "77777777000177", 1));
        locadoraB = locadoras.save(locadora("Ped Loc B", "ped-loc-b", "88888888000188", 1));
        onix = automoveis.save(carro(locadoraA, 1, "Onix", "219.00", "AAA1A11"));
        carroDeB = automoveis.save(carro(locadoraB, 1, "Argo", "199.00", "BBB2B22"));
        ana = clientes.save(cliente(locadoraA, "Ana", "12345678900"));
        bruno = clientes.save(cliente(locadoraA, "Bruno", "98765432100"));
        clienteDeB = clientes.save(cliente(locadoraB, "Carla", "11122233344"));
        atendente = funcionario(locadoraA, "atendente@ped-loc-a.com", PapelFuncionario.ATENDENTE);
        tokenAtendente = tokens.gerar(atendente);
        tokenDonoB = tokens.gerar(funcionario(locadoraB, "dono@ped-loc-b.com", PapelFuncionario.DONO));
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
    void fluxoCompleto() throws Exception {
        // Este teste cobre a retirada sem contrato; a trava do contrato está em ContratoAssinaturaIT
        locadoraA.setExigirContrato(false);
        locadoraA = locadoras.save(locadoraA);
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-11-24T09:00", "2026-11-27T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true,\"parecer\":\"Documentos ok\",\"documentosConferidos\":[\"CNH\"]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APROVADO"))
            .andExpect(jsonPath("$.parecer").value("Documentos ok"))
            .andExpect(jsonPath("$.clienteNome").value("Ana"))
            .andExpect(jsonPath("$.clienteCpf").value("12345678900"))
            .andExpect(jsonPath("$.clienteCelular").value("31988887777"));
        PedidoAluguel avaliado = pedidos.findById(id).orElseThrow();
        assertThat(avaliado.getAvaliadoPor().getId()).isEqualTo(atendente.getId());

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RETIRADO"));

        definirAgora(LocalDateTime.parse("2026-11-27T10:00"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-27T08:30\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DEVOLVIDO"))
            .andExpect(jsonPath("$.devolucaoReal").value("2026-11-27T08:30:00"));
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.DEVOLVIDO);
    }

    // ===================== KM, COMBUSTÍVEL E EXTRAS =====================

    // Pedido aprovado de 2 diárias (24/11 9h a 26/11 9h) com as regras gravadas: até 200 km por dia a R$ 0,80,
    // atraso a R$ 25,00 por hora e o mesmo nível de combustível
    private Long pedidoComRegrasGravadas() {
        locadoraA.setExigirContrato(false);
        locadoraA = locadoras.save(locadoraA);
        PedidoAluguel p = pedido(onix, ana, StatusPedido.APROVADO, "2026-11-24T09:00", "2026-11-26T09:00");
        p.setQuantidadeDiarias(2);
        p.setValorTotal(new BigDecimal("438.00"));
        p.setRegraCombustivel(RegraCombustivel.MESMO_NIVEL);
        p.setKmLimiteDia(200);
        p.setValorKmExcedente(new BigDecimal("0.80"));
        p.setTaxaAtrasoHora(new BigDecimal("25.00"));
        return pedidos.save(p).getId();
    }

    @Test
    void retiradaEDevolucaoComKmECombustivelCalculamOsExtras() throws Exception {
        Long id = pedidoComRegrasGravadas();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente)
                .content("{\"km\":10000,\"combustivel\":\"METADE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RETIRADO"))
            .andExpect(jsonPath("$.kmRetirada").value(10000))
            .andExpect(jsonPath("$.combustivelRetirada").value("METADE"))
            .andExpect(jsonPath("$.valorExtras").value(0));

        // 2 h e 30 min de atraso -> 3 h; 520 km rodados, 400 de franquia -> 120 km excedentes
        definirAgora(LocalDateTime.parse("2026-11-26T12:00"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\",\"km\":10520,\"combustivel\":\"UM_QUARTO\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DEVOLVIDO"))
            .andExpect(jsonPath("$.kmRetirada").value(10000))
            .andExpect(jsonPath("$.kmDevolucao").value(10520))
            .andExpect(jsonPath("$.combustivelDevolucao").value("UM_QUARTO"))
            .andExpect(jsonPath("$.kmExcedente").value(120))
            .andExpect(jsonPath("$.valorKmExtra").value(96.00))
            .andExpect(jsonPath("$.horasAtraso").value(3))
            .andExpect(jsonPath("$.valorAtraso").value(75.00))
            .andExpect(jsonPath("$.valorExtras").value(171.00))
            .andExpect(jsonPath("$.totalGeral").value(609.00))
            .andExpect(jsonPath("$.combustivelAbaixoDoCombinado").value(true));

        PedidoAluguel gravado = pedidos.findById(id).orElseThrow();
        assertThat(gravado.getValorExtras()).isEqualByComparingTo("171.00");
        assertThat(gravado.getKmExcedente()).isEqualTo(120);
        assertThat(gravado.getHorasAtraso()).isEqualTo(3);

        // O cliente vê os mesmos extras em Meus aluguéis
        mvc.perform(comToken(get("/api/cliente/pedidos"), tokens.gerar(ana)))
            .andExpect(jsonPath("$[0].valorExtras").value(171.00))
            .andExpect(jsonPath("$[0].kmExcedente").value(120))
            .andExpect(jsonPath("$[0].combustivelAbaixoDoCombinado").value(true));
    }

    @Test
    void extrasUsamAsRegrasGravadasENaoAsAtuaisDaLocadora() throws Exception {
        Long id = pedidoComRegrasGravadas();
        // Depois do pedido, o dono endurece as regras: 50 km por dia a R$ 5,00, atraso a R$ 100,00, tanque cheio
        locadoraA.setRegraCombustivel(RegraCombustivel.TANQUE_CHEIO);
        locadoraA.setKmLivre(false);
        locadoraA.setKmLimiteDia(50);
        locadoraA.setValorKmExcedente(new BigDecimal("5.00"));
        locadoraA.setTaxaAtrasoHora(new BigDecimal("100.00"));
        locadoraA = locadoras.save(locadoraA);

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente)
                .content("{\"km\":10000,\"combustivel\":\"METADE\"}"))
            .andExpect(status().isOk());
        definirAgora(LocalDateTime.parse("2026-11-26T12:00"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\",\"km\":10520,\"combustivel\":\"METADE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kmExcedente").value(120))
            .andExpect(jsonPath("$.valorKmExtra").value(96.00))
            .andExpect(jsonPath("$.valorAtraso").value(75.00))
            .andExpect(jsonPath("$.valorExtras").value(171.00))
            // Gravado: mesmo nível (METADE = METADE); a regra nova (tanque cheio) avisaria
            .andExpect(jsonPath("$.combustivelAbaixoDoCombinado").value(false));
    }

    @Test
    void extraDeAtrasoGigantescoDa400EmVezDe500() throws Exception {
        Long id = pedidoComRegrasGravadas();
        PedidoAluguel p = pedidos.findById(id).orElseThrow();
        p.setTaxaAtrasoHora(new BigDecimal("99999999.99"));
        pedidos.save(p);
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente))
            .andExpect(status().isOk());
        definirAgora(LocalDateTime.parse("2026-11-26T12:00"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(
                "O valor passou do limite que o sistema aceita. Confira as datas e os valores."));
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.RETIRADO);
    }

    @Test
    void kmDaDevolucaoMenorQueODaRetiradaDa400() throws Exception {
        Long id = pedidoComRegrasGravadas();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente)
                .content("{\"km\":10000}"))
            .andExpect(status().isOk());
        definirAgora(LocalDateTime.parse("2026-11-26T12:00"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T08:00\",\"km\":9999}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O km da devolução não pode ser menor que o da retirada"));
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.RETIRADO);
    }

    @Test
    void kmNegativoECombustivelInvalidoDao400() throws Exception {
        Long id = pedidoComRegrasGravadas();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente)
                .content("{\"km\":-1}"))
            .andExpect(status().isBadRequest());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente)
                .content("{\"combustivel\":\"MEIO\"}"))
            .andExpect(status().isBadRequest());
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.APROVADO);
    }

    @Test
    void segundaRetiradaDoMesmoCarroSemDevolverORecusa() throws Exception {
        locadoraA.setExigirContrato(false);
        locadoraA = locadoras.save(locadoraA);
        Long primeiro = pedido(onix, ana, StatusPedido.APROVADO, "2026-11-24T09:00", "2026-11-26T09:00").getId();
        Long segundo = pedido(onix, bruno, StatusPedido.APROVADO, "2026-11-24T09:00", "2026-11-26T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + primeiro + "/retirada"), tokenAtendente))
            .andExpect(status().isOk());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + segundo + "/retirada"), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O carro ainda não foi devolvido do pedido nº " + primeiro
                    + ". Registre a devolução dele antes."));
        assertThat(pedidos.findById(segundo).orElseThrow().getStatus()).isEqualTo(StatusPedido.APROVADO);

        definirAgora(LocalDateTime.parse("2026-11-26T10:00"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + primeiro + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T08:30\"}"))
            .andExpect(status().isOk());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + segundo + "/retirada"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RETIRADO"));
    }

    @Test
    void fluxoSemKmContinuaIgual() throws Exception {
        Long id = pedidoComRegrasGravadas();
        // PATCH sem corpo, como hoje
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RETIRADO"))
            .andExpect(jsonPath("$.kmRetirada").doesNotExist());
        definirAgora(LocalDateTime.parse("2026-11-26T10:00"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T08:30\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DEVOLVIDO"))
            .andExpect(jsonPath("$.kmExcedente").doesNotExist())
            .andExpect(jsonPath("$.horasAtraso").value(0))
            .andExpect(jsonPath("$.valorExtras").value(0))
            .andExpect(jsonPath("$.totalGeral").value(438.00))
            .andExpect(jsonPath("$.combustivelAbaixoDoCombinado").value(false));
        assertThat(pedidos.findById(id).orElseThrow().getValorExtras()).isEqualByComparingTo("0.00");
    }

    @Test
    void pedidoAntigoSemRegrasNaoCalculaNada() throws Exception {
        locadoraA.setExigirContrato(false);
        locadoraA = locadoras.save(locadoraA);
        Long id = pedido(onix, ana, StatusPedido.APROVADO, "2026-11-24T09:00", "2026-11-26T09:00").getId();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente)
                .content("{\"km\":10000,\"combustivel\":\"CHEIO\"}"))
            .andExpect(status().isOk());
        definirAgora(LocalDateTime.parse("2026-11-27T12:00"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-27T11:00\",\"km\":15000,\"combustivel\":\"VAZIO\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kmDevolucao").value(15000))
            .andExpect(jsonPath("$.kmExcedente").doesNotExist())
            .andExpect(jsonPath("$.horasAtraso").doesNotExist())
            .andExpect(jsonPath("$.valorExtras").value(0))
            .andExpect(jsonPath("$.combustivelAbaixoDoCombinado").value(false));
    }

    // ===================== PRÉVIA E CORREÇÃO DA DEVOLUÇÃO =====================

    // Pedido de pedidoComRegrasGravadas já retirado com 10.000 km, e o relógio em 26/11 12h
    private Long pedidoRetiradoComKm() throws Exception {
        Long id = pedidoComRegrasGravadas();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente)
                .content("{\"km\":10000,\"combustivel\":\"METADE\"}"))
            .andExpect(status().isOk());
        definirAgora(LocalDateTime.parse("2026-11-26T12:00"));
        return id;
    }

    private String tokenDonoA() {
        return tokens.gerar(funcionario(locadoraA, "dono@ped-loc-a.com", PapelFuncionario.DONO));
    }

    @Test
    void previaDaDevolucaoCalculaOsExtrasENaoGravaNada() throws Exception {
        Long id = pedidoRetiradoComKm();
        mvc.perform(comToken(post("/api/locadora/pedidos/" + id + "/devolucao/previa"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\",\"km\":10520,\"combustivel\":\"UM_QUARTO\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kmRodado").value(520))
            .andExpect(jsonPath("$.kmExcedente").value(120))
            .andExpect(jsonPath("$.valorKmExtra").value(96.00))
            .andExpect(jsonPath("$.horasAtraso").value(3))
            .andExpect(jsonPath("$.valorAtraso").value(75.00))
            .andExpect(jsonPath("$.valorExtras").value(171.00))
            .andExpect(jsonPath("$.totalGeral").value(609.00));

        PedidoAluguel depois = pedidos.findById(id).orElseThrow();
        assertThat(depois.getStatus()).isEqualTo(StatusPedido.RETIRADO);
        assertThat(depois.getKmDevolucao()).isNull();
        assertThat(depois.getCombustivelDevolucao()).isNull();
        assertThat(depois.getDevolucaoReal()).isNull();
        assertThat(depois.getKmExcedente()).isNull();
        assertThat(depois.getValorExtras()).isEqualByComparingTo("0.00");
    }

    @Test
    void previaSemKmNaoTemKmRodadoEValidaComoADevolucao() throws Exception {
        Long id = pedidoRetiradoComKm();
        mvc.perform(comToken(post("/api/locadora/pedidos/" + id + "/devolucao/previa"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T08:30\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kmRodado").doesNotExist())
            .andExpect(jsonPath("$.kmExcedente").doesNotExist())
            .andExpect(jsonPath("$.horasAtraso").value(0))
            .andExpect(jsonPath("$.valorExtras").value(0));
        mvc.perform(comToken(post("/api/locadora/pedidos/" + id + "/devolucao/previa"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\",\"km\":9999}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O km da devolução não pode ser menor que o da retirada"));
        mvc.perform(comToken(post("/api/locadora/pedidos/" + id + "/devolucao/previa"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T13:00\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A devolução não pode ser no futuro"));
    }

    @Test
    void donoCorrigeADevolucaoEOsExtrasSaoRecalculados() throws Exception {
        Long id = pedidoRetiradoComKm();
        // Digitou 101.200 em vez de 10.120: 90.800 km excedentes
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\",\"km\":101200,\"combustivel\":\"METADE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kmExcedente").value(90800))
            .andExpect(jsonPath("$.valorExtras").value(72715.00));

        String tokenDono = tokenDonoA();
        // A prévia da correção também vale para o dono
        mvc.perform(comToken(post("/api/locadora/pedidos/" + id + "/devolucao/previa"), tokenDono)
                .content("{\"devolucaoReal\":\"2026-11-26T09:00\",\"km\":10120,\"combustivel\":\"METADE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kmRodado").value(120))
            .andExpect(jsonPath("$.valorExtras").value(0));

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenDono)
                .content("{\"devolucaoReal\":\"2026-11-26T09:00\",\"km\":10120,\"combustivel\":\"METADE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DEVOLVIDO"))
            .andExpect(jsonPath("$.kmDevolucao").value(10120))
            .andExpect(jsonPath("$.kmExcedente").value(0))
            .andExpect(jsonPath("$.horasAtraso").value(0))
            .andExpect(jsonPath("$.valorExtras").value(0))
            .andExpect(jsonPath("$.totalGeral").value(438.00));

        PedidoAluguel corrigido = pedidos.findById(id).orElseThrow();
        assertThat(corrigido.getStatus()).isEqualTo(StatusPedido.DEVOLVIDO);
        assertThat(corrigido.getKmDevolucao()).isEqualTo(10120);
        assertThat(corrigido.getDevolucaoReal()).isEqualTo(LocalDateTime.parse("2026-11-26T09:00"));
        assertThat(corrigido.getValorExtras()).isEqualByComparingTo("0.00");
    }

    @Test
    void atendenteNaoCorrigeUmaDevolucaoJaRegistrada() throws Exception {
        Long id = pedidoRetiradoComKm();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\",\"km\":10520}"))
            .andExpect(status().isOk());

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T09:00\",\"km\":10120}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.mensagem").value("Só o dono pode corrigir uma devolução já registrada"));
        mvc.perform(comToken(post("/api/locadora/pedidos/" + id + "/devolucao/previa"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T09:00\",\"km\":10120}"))
            .andExpect(status().isForbidden());

        PedidoAluguel igual = pedidos.findById(id).orElseThrow();
        assertThat(igual.getKmDevolucao()).isEqualTo(10520);
        assertThat(igual.getValorExtras()).isEqualByComparingTo("171.00");
    }

    @Test
    void outraLocadoraRecebe404NaPreviaENaCorrecao() throws Exception {
        Long id = pedidoRetiradoComKm();
        tokenDonoB = tokens.gerar(funcionarios.buscarPorEmail("dono@ped-loc-b.com").orElseThrow());
        mvc.perform(comToken(post("/api/locadora/pedidos/" + id + "/devolucao/previa"), tokenDonoB)
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\",\"km\":10520}"))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\",\"km\":10520}"))
            .andExpect(status().isOk());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenDonoB)
                .content("{\"devolucaoReal\":\"2026-11-26T09:00\",\"km\":10120}"))
            .andExpect(status().isNotFound());
        assertThat(pedidos.findById(id).orElseThrow().getKmDevolucao()).isEqualTo(10520);
    }

    // ===================== PAGAMENTO DOS EXTRAS =====================

    @Test
    void extrasSaoPagosAParteECorrecaoComOutroValorVoltaAACombinar() throws Exception {
        locadoraA.setChavePix("pix@estrela.com");
        Long id = pedidoRetiradoComKm();
        locadoraA = locadoras.save(locadoraA);
        String tokenAna = tokens.gerar(ana);

        // O aluguel foi pago antes; sem extras ainda, a rota dos extras recusa
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento"), tokenAtendente).content("{\"pago\":true}"))
            .andExpect(status().isOk());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento-extras"), tokenAtendente).content("{\"pago\":true}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Este pedido não tem extras para pagar"));

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\",\"km\":10520}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacaoPagamento").value("PAGO"))
            .andExpect(jsonPath("$.extrasPagos").value(false));

        // Aluguel pago, extras em aberto: o cliente volta a ver a chave Pix
        assertThat(chavePixDoCliente(tokenAna, id)).isEqualTo("pix@estrela.com");

        String tokenAtendenteB = tokens.gerar(funcionario(locadoraB, "atendente@ped-loc-b.com", PapelFuncionario.ATENDENTE));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento-extras"), tokenAtendenteB).content("{\"pago\":true}"))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento-extras"), tokenAtendente).content("{}"))
            .andExpect(status().isBadRequest());

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento-extras"), tokenAtendente).content("{\"pago\":true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.extrasPagos").value(true))
            .andExpect(jsonPath("$.situacaoPagamento").value("PAGO"));
        assertThat(pedidos.findById(id).orElseThrow().isExtrasPagos()).isTrue();
        assertThat(chavePixDoCliente(tokenAna, id)).isNull();

        // O dono corrige o km e os extras mudam: o pagamento dos extras volta a "a combinar"
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenDonoA())
                .content("{\"devolucaoReal\":\"2026-11-26T11:30\",\"km\":10420}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valorExtras").value(91.00))
            .andExpect(jsonPath("$.extrasPagos").value(false));
        assertThat(chavePixDoCliente(tokenAna, id)).isEqualTo("pix@estrela.com");

        // Desfazer também vale
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento-extras"), tokenAtendente).content("{\"pago\":true}"))
            .andExpect(jsonPath("$.extrasPagos").value(true));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento-extras"), tokenAtendente).content("{\"pago\":false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.extrasPagos").value(false));
    }

    // ===================== PAGAMENTO E CHAVE PIX =====================

    @Test
    void equipeMarcaEDesmarcaOPagamento() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.APROVADO, "2026-12-12T09:00", "2026-12-14T09:00").getId();

        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenAtendente))
            .andExpect(jsonPath("$.content[0].situacaoPagamento").value("A_COMBINAR"))
            .andExpect(jsonPath("$.content[0].pagoEm").value((Object) null));

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento"), tokenAtendente).content("{\"pago\":true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacaoPagamento").value("PAGO"))
            .andExpect(jsonPath("$.pagoEm").value(startsWith("2026-11-24T10:00")));
        assertThat(pedidos.findById(id).orElseThrow().getPagoEm()).isBetween(AGORA, AGORA.plusMinutes(1));

        // Marcar de novo não muda o dia em que foi pago
        definirAgora(LocalDateTime.parse("2026-11-25T10:00"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento"), tokenAtendente).content("{\"pago\":true}"))
            .andExpect(jsonPath("$.pagoEm").value(startsWith("2026-11-24T10:00")));

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento"), tokenAtendente).content("{\"pago\":false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacaoPagamento").value("A_COMBINAR"))
            .andExpect(jsonPath("$.pagoEm").value((Object) null));
        assertThat(pedidos.findById(id).orElseThrow().getPagoEm()).isNull();
    }

    @Test
    void pagamentoExigePagoEPedidoDaPropriaLocadora() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.APROVADO, "2026-12-12T09:00", "2026-12-14T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento"), tokenAtendente).content("{}"))
            .andExpect(status().isBadRequest());

        // O dono de outra locadora não enxerga o pedido
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento"), tokenDonoB).content("{\"pago\":true}"))
            .andExpect(status().isNotFound());
        assertThat(pedidos.findById(id).orElseThrow().getSituacaoPagamento())
            .isEqualTo(br.pucminas.aluguelcarros.model.SituacaoPagamento.A_COMBINAR);
    }

    @Test
    void marcarComoPagoSoComPedidoAprovadoRetiradoOuDevolvido() throws Exception {
        int dia = 10;
        for (StatusPedido invalido : List.of(StatusPedido.EM_ANALISE, StatusPedido.REPROVADO, StatusPedido.CANCELADO)) {
            Long id = pedido(onix, ana, invalido, "2026-12-" + dia + "T09:00", "2026-12-" + (dia + 1) + "T09:00").getId();
            dia += 2;
            mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento"), tokenAtendente).content("{\"pago\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Só dá para marcar como pago um pedido aprovado, retirado ou devolvido"));
            assertThat(pedidos.findById(id).orElseThrow().getSituacaoPagamento())
                .isEqualTo(br.pucminas.aluguelcarros.model.SituacaoPagamento.A_COMBINAR);
        }
        for (StatusPedido valido : List.of(StatusPedido.APROVADO, StatusPedido.RETIRADO, StatusPedido.DEVOLVIDO)) {
            Long id = pedido(onix, ana, valido, "2026-12-" + dia + "T09:00", "2026-12-" + (dia + 1) + "T09:00").getId();
            dia += 2;
            mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento"), tokenAtendente).content("{\"pago\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacaoPagamento").value("PAGO"));
        }
    }

    @Test
    void pedidoPagoECanceladoConsegueDesfazerOPagamento() throws Exception {
        PedidoAluguel p = pedido(onix, ana, StatusPedido.APROVADO, "2026-12-12T09:00", "2026-12-14T09:00");
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + p.getId() + "/pagamento"), tokenAtendente).content("{\"pago\":true}"))
            .andExpect(status().isOk());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + p.getId() + "/cancelar"), tokenAtendente))
            .andExpect(status().isOk());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + p.getId() + "/pagamento"), tokenAtendente).content("{\"pago\":false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELADO"))
            .andExpect(jsonPath("$.situacaoPagamento").value("A_COMBINAR"));
    }

    @Test
    void atendenteDeOutraLocadoraRecebe404NoPagamento() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.APROVADO, "2026-12-12T09:00", "2026-12-14T09:00").getId();
        String tokenAtendenteB = tokens.gerar(funcionario(locadoraB, "atendente@ped-loc-b.com", PapelFuncionario.ATENDENTE));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/pagamento"), tokenAtendenteB).content("{\"pago\":true}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void chavePixSoVaiParaOClienteComPedidoAprovadoENaoPago() throws Exception {
        locadoraA.setChavePix("pix@estrela.com");
        locadoraA = locadoras.save(locadoraA);
        Long aprovado = pedido(onix, ana, StatusPedido.APROVADO, "2026-12-12T09:00", "2026-12-14T09:00").getId();
        Long emAnalise = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-20T09:00", "2026-12-22T09:00").getId();
        String tokenAna = tokens.gerar(ana);

        // Cliente: a chave só vem no aprovado e não pago
        assertThat(chavePixDoCliente(tokenAna, aprovado)).isEqualTo("pix@estrela.com");
        assertThat(chavePixDoCliente(tokenAna, emAnalise)).isNull();

        // A equipe nunca recebe a chave na lista de pedidos
        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenAtendente))
            .andExpect(jsonPath("$.content[0].chavePix").value((Object) null))
            .andExpect(jsonPath("$.content[1].chavePix").value((Object) null));

        // Depois de pago, a chave some para o cliente
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + aprovado + "/pagamento"), tokenAtendente).content("{\"pago\":true}"))
            .andExpect(jsonPath("$.chavePix").value((Object) null));
        assertThat(chavePixDoCliente(tokenAna, aprovado)).isNull();

        // Sem chave cadastrada, nada aparece
        locadoraA.setChavePix(null);
        locadoraA = locadoras.save(locadoraA);
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + aprovado + "/pagamento"), tokenAtendente).content("{\"pago\":false}"));
        assertThat(chavePixDoCliente(tokenAna, aprovado)).isNull();
    }

    // O campo chavePix do pedido, na lista que o cliente recebe (nulo quando não vai)
    private String chavePixDoCliente(String token, Long pedidoId) throws Exception {
        String corpo = mvc.perform(comToken(get("/api/cliente/pedidos"), token)).andReturn().getResponse().getContentAsString();
        for (tools.jackson.databind.JsonNode no : new tools.jackson.databind.ObjectMapper().readTree(corpo)) {
            if (no.get("id").asLong() == pedidoId) {
                return no.get("chavePix").isNull() ? null : no.get("chavePix").asString();
            }
        }
        throw new AssertionError("Pedido " + pedidoId + " fora da lista");
    }

    @Test
    void pedidoTrazAsRegrasGravadasParaOComprovante() throws Exception {
        PedidoAluguel p = pedido(onix, ana, StatusPedido.APROVADO, "2026-12-12T09:00", "2026-12-14T09:00");
        p.setKmLimiteDia(200);
        p.setValorKmExcedente(new BigDecimal("0.80"));
        p.setFranquiaSeguro(new BigDecimal("2000.00"));
        pedidos.save(p);
        mvc.perform(comToken(get("/api/cliente/pedidos"), tokens.gerar(ana)))
            .andExpect(jsonPath("$[0].regras.kmLimiteDia").value(200))
            .andExpect(jsonPath("$[0].regras.kmLivre").value(false))
            .andExpect(jsonPath("$[0].regras.franquiaSeguro").value(2000.00));
    }

    @Test
    void reprovarLiberaOPeriodo() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-12T09:00", "2026-12-14T09:00").getId();
        String pedidoDeBruno = "{\"automovelId\":" + onix.getId()
                + ",\"retirada\":\"2026-12-12T09:00\",\"devolucao\":\"2026-12-14T09:00\"}";
        String tokenBruno = tokens.gerar(bruno);

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenBruno).content(pedidoDeBruno))
            .andExpect(status().isBadRequest());

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":false,\"parecer\":\"CNH vencida\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REPROVADO"))
            .andExpect(jsonPath("$.parecer").value("CNH vencida"));

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenBruno).content(pedidoDeBruno))
            .andExpect(status().isCreated());
    }

    @Test
    void aprovarSemMarcarOsDocumentosRecusaENadaMuda() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-11-24T09:00", "2026-11-27T09:00").getId();

        // Sem a lista (front antigo), com lista vazia ou com outro documento: 400 claro, o pedido segue em análise
        for (String corpo : new String[] {"{\"aprovado\":true}",
                "{\"aprovado\":true,\"documentosConferidos\":[]}",
                "{\"aprovado\":true,\"documentosConferidos\":[\"CAUCAO\"]}"}) {
            mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Marque os documentos recebidos para aprovar: CNH."));
        }
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.EM_ANALISE);
    }

    @Test
    void aprovarComTodosOsDocumentosMarcadosPassaEMensagemListaOsNomes() throws Exception {
        onix.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH, DocumentoExigido.COMPROVANTE_RESIDENCIA,
                DocumentoExigido.CAUCAO));
        automoveis.save(onix);
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-11-24T09:00", "2026-11-27T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true,\"documentosConferidos\":[\"CNH\"]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(
                "Marque os documentos recebidos para aprovar: comprovante de residência, caução."));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true,\"documentosConferidos\":[\"CNH\",\"COMPROVANTE_RESIDENCIA\","
                        + "\"CAUCAO\",\"OUTRO\"]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APROVADO"));
    }

    @Test
    void carroSemDocumentosExigidosAprovaComListaNulaEReprovarNaoExigeLista() throws Exception {
        onix.setDocumentosExigidos(EnumSet.noneOf(DocumentoExigido.class));
        automoveis.save(onix);
        Long semDocumentos = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-11-24T09:00", "2026-11-27T09:00").getId();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + semDocumentos + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true,\"documentosConferidos\":null}"))
            .andExpect(status().isOk());

        onix.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH));
        automoveis.save(onix);
        Long reprovado = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-10T09:00", "2026-12-12T09:00").getId();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + reprovado + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":false,\"parecer\":\"Sem CNH\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REPROVADO"));
    }

    @Test
    void aprovarComAprovarClienteSoMudaClienteAguardando() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-12T09:00", "2026-12-14T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true,\"aprovarCliente\":true,\"documentosConferidos\":[\"CNH\"]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APROVADO"));
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSituacao()).isEqualTo(SituacaoCliente.APROVADO);
    }

    @Test
    void aprovarComAprovarClienteBloqueadoDa400EOPedidoContinuaEmAnalise() throws Exception {
        ana.setSituacao(SituacaoCliente.BLOQUEADO);
        clientes.save(ana);
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-12T09:00", "2026-12-14T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true,\"aprovarCliente\":true,\"documentosConferidos\":[\"CNH\"]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem")
                .value("Este cliente está bloqueado. Desbloqueie o cadastro antes de aprovar o pedido"));
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.EM_ANALISE);
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSituacao()).isEqualTo(SituacaoCliente.BLOQUEADO);
    }

    // Cliente bloqueado depois de pedir: aprovar o pedido dá 400, com aprovarCliente true, false ou ausente
    @Test
    void aprovarPedidoDeClienteBloqueadoDa400MesmoSemAprovarCliente() throws Exception {
        ana.setSituacao(SituacaoCliente.BLOQUEADO);
        clientes.save(ana);
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-12T09:00", "2026-12-14T09:00").getId();

        for (String corpo : new String[] {"{\"aprovado\":true,\"aprovarCliente\":false,\"documentosConferidos\":[\"CNH\"]}", "{\"aprovado\":true}",
                "{\"aprovado\":true,\"aprovarCliente\":true,\"documentosConferidos\":[\"CNH\"]}"}) {
            mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem")
                    .value("Este cliente está bloqueado. Desbloqueie o cadastro antes de aprovar o pedido"));
        }
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.EM_ANALISE);
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSituacao()).isEqualTo(SituacaoCliente.BLOQUEADO);
    }

    @Test
    void reprovarPedidoDeClienteBloqueadoFunciona() throws Exception {
        ana.setSituacao(SituacaoCliente.BLOQUEADO);
        clientes.save(ana);
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-12T09:00", "2026-12-14T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":false,\"parecer\":\"Cadastro bloqueado\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REPROVADO"));
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSituacao()).isEqualTo(SituacaoCliente.BLOQUEADO);
    }

    // A retirada não registrou km: a devolução com km é aceita e não cobra km extra, mesmo com limite no pedido
    @Test
    void devolucaoComKmQuandoARetiradaNaoRegistrouKmNaoCobraKmExtra() throws Exception {
        Long id = pedidoComRegrasGravadas();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kmRetirada").doesNotExist());
        definirAgora(LocalDateTime.parse("2026-11-26T10:00"));

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-26T08:30\",\"km\":987654}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DEVOLVIDO"))
            .andExpect(jsonPath("$.kmDevolucao").value(987654))
            .andExpect(jsonPath("$.kmExcedente").doesNotExist())
            .andExpect(jsonPath("$.valorKmExtra").doesNotExist())
            .andExpect(jsonPath("$.valorExtras").value(0))
            .andExpect(jsonPath("$.totalGeral").value(438.00));
        PedidoAluguel gravado = pedidos.findById(id).orElseThrow();
        assertThat(gravado.getKmDevolucao()).isEqualTo(987654);
        assertThat(gravado.getValorExtras()).isEqualByComparingTo("0.00");
    }

    @Test
    void reprovarExigeMotivo() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-12T09:00", "2026-12-14T09:00").getId();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":false,\"parecer\":\"  \"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe o motivo da reprovação"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true,\"parecer\":\"" + "x".repeat(501) + "\"}"))
            .andExpect(status().isBadRequest());
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.EM_ANALISE);
    }

    @Test
    void devolucaoAntecipadaLiberaAntes() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.RETIRADO, "2026-12-10T09:00", "2026-12-14T09:00").getId();
        definirAgora(LocalDateTime.parse("2026-12-12T10:00"));

        mvc.perform(get("/api/l/ped-loc-a/automoveis")
                .param("retirada", "2026-12-13T09:00").param("devolucao", "2026-12-15T09:00"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].livre").value(false));

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-12-12T09:00\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DEVOLVIDO"));

        mvc.perform(get("/api/l/ped-loc-a/automoveis")
                .param("retirada", "2026-12-13T09:00").param("devolucao", "2026-12-15T09:00"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].livre").value(true));
        mvc.perform(get("/api/l/ped-loc-a/automoveis")
                .param("retirada", "2026-12-12T11:00").param("devolucao", "2026-12-15T09:00"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].livre").value(false))
            .andExpect(jsonPath("$[0].livreAPartirDe").value("2026-12-13"));
    }

    @Test
    void devolucaoRealValidaAsDatas() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.RETIRADO, "2026-11-20T09:00", "2026-11-26T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-19T09:00\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A devolução não pode ser antes da retirada"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-25T09:00\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A devolução não pode ser no futuro"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{}"))
            .andExpect(status().isBadRequest());
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.RETIRADO);
    }

    @Test
    void cancelaPedidoAprovado() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.APROVADO, "2026-12-12T09:00", "2026-12-14T09:00").getId();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/cancelar"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELADO"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/cancelar"), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Só é possível cancelar pedidos aprovados"));
    }

    @Test
    void naoAvaliaForaDeAnalise() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.APROVADO, "2026-12-12T09:00", "2026-12-14T09:00").getId();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Só é possível avaliar pedidos em análise"));
    }

    @Test
    void naoRetiraSemAprovar() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-12T09:00", "2026-12-14T09:00").getId();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Só é possível registrar a retirada de pedidos aprovados"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-24T09:00\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Só é possível registrar a devolução de pedidos retirados"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/cancelar"), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Só é possível cancelar pedidos aprovados"));
    }

    @Test
    void naoMarcaRetiradaAntesDoDiaAgendado() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.APROVADO, "2026-12-12T09:00", "2026-12-14T09:00").getId();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/retirada"), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A retirada só pode ser marcada a partir do dia agendado (12/12)."));
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.APROVADO);
    }

    @Test
    void naoAprovaPedidoComRetiradaVencida() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-11-20T09:00", "2026-11-22T09:00").getId();
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A data de retirada deste pedido já passou."));
        // Reprovar um pedido vencido continua possível
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":false,\"parecer\":\"Vencido\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void segundaGravacaoDoMesmoPedidoFalhaPorVersao() {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-12T09:00", "2026-12-14T09:00").getId();
        PedidoAluguel daEquipe = pedidos.findById(id).orElseThrow();
        PedidoAluguel doCliente = pedidos.findById(id).orElseThrow();

        daEquipe.setStatus(StatusPedido.APROVADO);
        pedidos.save(daEquipe);

        doCliente.setStatus(StatusPedido.CANCELADO);
        assertThatThrownBy(() -> pedidos.saveAndFlush(doCliente))
            .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(pedidos.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.APROVADO);
    }

    @Test
    void isolamento() throws Exception {
        Long deB = pedido(carroDeB, clienteDeB, StatusPedido.EM_ANALISE, "2026-12-12T09:00", "2026-12-14T09:00").getId();
        pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-12T09:00", "2026-12-14T09:00");

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + deB + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true}"))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + deB + "/retirada"), tokenAtendente))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + deB + "/devolucao"), tokenAtendente)
                .content("{\"devolucaoReal\":\"2026-11-24T09:00\"}"))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + deB + "/cancelar"), tokenAtendente))
            .andExpect(status().isNotFound());
        assertThat(pedidos.findById(deB).orElseThrow().getStatus()).isEqualTo(StatusPedido.EM_ANALISE);

        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].clienteNome").value("Ana"));
        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenDonoB))
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].clienteNome").value("Carla"));
    }

    @Test
    void clienteNaoAcessaPedidosDaLocadora() throws Exception {
        mvc.perform(comToken(get("/api/locadora/pedidos"), tokens.gerar(ana)))
            .andExpect(status().isForbidden());
    }

    @Test
    void filtroPorStatusEPaginacao() throws Exception {
        for (int i = 0; i < 25; i++) {
            StatusPedido st = i < 10 ? StatusPedido.APROVADO : StatusPedido.EM_ANALISE;
            pedido(onix, ana, st, LocalDateTime.parse("2026-12-01T09:00").plusDays(i).toString(),
                    LocalDateTime.parse("2026-12-01T09:00").plusDays(i).plusHours(5).toString());
        }
        mvc.perform(comToken(get("/api/locadora/pedidos?size=20"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page.totalElements").value(25))
            .andExpect(jsonPath("$.page.totalPages").value(2))
            .andExpect(jsonPath("$.content.length()").value(20))
            .andExpect(jsonPath("$.content[0].retirada").value("2026-12-01T09:00:00"));
        mvc.perform(comToken(get("/api/locadora/pedidos?size=20&page=1"), tokenAtendente))
            .andExpect(jsonPath("$.content.length()").value(5));
        mvc.perform(comToken(get("/api/locadora/pedidos?status=APROVADO"), tokenAtendente))
            .andExpect(jsonPath("$.page.totalElements").value(10));
        mvc.perform(comToken(get("/api/locadora/pedidos?status=APROVADO,EM_ANALISE"), tokenAtendente))
            .andExpect(jsonPath("$.page.totalElements").value(25));
        mvc.perform(comToken(get("/api/locadora/pedidos?status=DEVOLVIDO"), tokenAtendente))
            .andExpect(jsonPath("$.page.totalElements").value(0));
        mvc.perform(comToken(get("/api/locadora/pedidos?status=VOANDO"), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Status inválido: VOANDO"));
    }

    @Test
    void buscaPeloNumeroDoPedidoSoNaPropriaLocadora() throws Exception {
        Long meu = pedido(onix, ana, StatusPedido.APROVADO, "2026-12-01T09:00", "2026-12-03T09:00").getId();
        pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-05T09:00", "2026-12-07T09:00");
        Long alheio = pedido(carroDeB, clienteDeB, StatusPedido.APROVADO, "2026-12-01T09:00", "2026-12-03T09:00").getId();

        // O número vale no lugar do status (mesmo com status de outro valor)
        mvc.perform(comToken(get("/api/locadora/pedidos?numero=" + meu + "&status=EM_ANALISE"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].id").value(meu));
        mvc.perform(comToken(get("/api/locadora/pedidos?numero=" + alheio), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void aprovarComAprovarClienteMudaSituacao() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-11-24T09:00", "2026-11-27T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true,\"aprovarCliente\":true,\"documentosConferidos\":[\"CNH\"]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APROVADO"));
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSituacao()).isEqualTo(SituacaoCliente.APROVADO);
    }

    @Test
    void aprovarSemAprovarClienteNaoMuda() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-11-24T09:00", "2026-11-27T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":true,\"aprovarCliente\":false,\"documentosConferidos\":[\"CNH\"]}"))
            .andExpect(status().isOk());
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSituacao()).isEqualTo(SituacaoCliente.AGUARDANDO);
    }

    @Test
    void reprovarIgnoraAprovarCliente() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-11-24T09:00", "2026-11-27T09:00").getId();

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + id + "/avaliacao"), tokenAtendente)
                .content("{\"aprovado\":false,\"parecer\":\"Sem CNH\",\"aprovarCliente\":true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REPROVADO"));
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSituacao()).isEqualTo(SituacaoCliente.AGUARDANDO);
    }

    @Test
    void pedidoDaEquipeTrazSituacaoDoCliente() throws Exception {
        Long id = pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-11-24T09:00", "2026-11-27T09:00").getId();

        mvc.perform(comToken(get("/api/locadora/pedidos?status=EM_ANALISE"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(id))
            .andExpect(jsonPath("$.content[0].situacaoCliente").value("AGUARDANDO"));
    }

    @Test
    void equipeMudaSituacaoDoCliente() throws Exception {
        mvc.perform(comToken(patch("/api/locadora/clientes/" + ana.getId() + "/situacao"), tokenAtendente)
                .content("{\"situacao\":\"BLOQUEADO\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(ana.getId()))
            .andExpect(jsonPath("$.situacao").value("BLOQUEADO"));
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSituacao()).isEqualTo(SituacaoCliente.BLOQUEADO);
    }

    @Test
    void situacaoAguardandoDa400() throws Exception {
        mvc.perform(comToken(patch("/api/locadora/clientes/" + ana.getId() + "/situacao"), tokenAtendente)
                .content("{\"situacao\":\"AGUARDANDO\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Escolha aprovar ou bloquear"));
    }

    @Test
    void situacaoDeClienteDeOutraLocadoraDa404() throws Exception {
        mvc.perform(comToken(patch("/api/locadora/clientes/" + clienteDeB.getId() + "/situacao"), tokenAtendente)
                .content("{\"situacao\":\"APROVADO\"}"))
            .andExpect(status().isNotFound());
        assertThat(clientes.findById(clienteDeB.getId()).orElseThrow().getSituacao()).isEqualTo(SituacaoCliente.AGUARDANDO);
    }

    @Test
    void resumoDoDiaContaComORelogioFixo() throws Exception {
        // hoje = 24/11 às 10h; as contagens são só da locadora A
        pedido(onix, ana, StatusPedido.APROVADO, "2026-11-24T08:00", "2026-11-26T08:00");   // retirada hoje (de manhã cedo)
        pedido(onix, bruno, StatusPedido.APROVADO, "2026-11-24T23:30", "2026-11-26T23:30"); // retirada hoje (à noite)
        pedido(onix, ana, StatusPedido.APROVADO, "2026-11-25T00:00", "2026-11-27T00:00");   // amanhã: não conta
        pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-11-24T09:00", "2026-11-25T09:00"); // retirada hoje, mas em análise
        pedido(onix, bruno, StatusPedido.RETIRADO, "2026-11-22T09:00", "2026-11-24T18:00"); // devolução hoje
        pedido(onix, ana, StatusPedido.RETIRADO, "2026-11-22T09:00", "2026-11-25T09:00");   // devolução amanhã: não conta
        pedido(onix, bruno, StatusPedido.DEVOLVIDO, "2026-11-20T09:00", "2026-11-24T09:00"); // já devolvido: não conta
        pedido(onix, ana, StatusPedido.EM_ANALISE, "2026-12-20T09:00", "2026-12-22T09:00"); // esperando resposta
        pedido(carroDeB, clienteDeB, StatusPedido.APROVADO, "2026-11-24T09:00", "2026-11-26T09:00"); // outra locadora

        mvc.perform(comToken(get("/api/locadora/pedidos/resumo-do-dia"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.retiradasHoje").value(2))
            .andExpect(jsonPath("$.devolucoesHoje").value(1))
            .andExpect(jsonPath("$.esperandoResposta").value(2));
        mvc.perform(comToken(get("/api/locadora/pedidos/resumo-do-dia"), tokenDonoB))
            .andExpect(jsonPath("$.retiradasHoje").value(1))
            .andExpect(jsonPath("$.devolucoesHoje").value(0))
            .andExpect(jsonPath("$.esperandoResposta").value(0));
    }

    @Test
    void filtroPorDiaTrazSoOsDeHoje() throws Exception {
        Long retiradaHoje = pedido(onix, ana, StatusPedido.APROVADO, "2026-11-24T08:00", "2026-11-26T08:00").getId();
        pedido(onix, ana, StatusPedido.APROVADO, "2026-11-25T08:00", "2026-11-26T08:00");
        pedido(onix, bruno, StatusPedido.EM_ANALISE, "2026-11-24T09:00", "2026-11-25T09:00");
        Long devolucaoHoje = pedido(onix, bruno, StatusPedido.RETIRADO, "2026-11-22T09:00", "2026-11-24T18:00").getId();
        pedido(onix, ana, StatusPedido.RETIRADO, "2026-11-22T09:00", "2026-11-25T09:00");

        mvc.perform(comToken(get("/api/locadora/pedidos").param("dia", "retirada"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].id").value(retiradaHoje));
        mvc.perform(comToken(get("/api/locadora/pedidos").param("dia", "devolucao"), tokenAtendente))
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].id").value(devolucaoHoje));
        mvc.perform(comToken(get("/api/locadora/pedidos").param("dia", "ontem"), tokenAtendente))
            .andExpect(status().isBadRequest());
        // sem o filtro, a lista continua trazendo tudo
        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenAtendente))
            .andExpect(jsonPath("$.content.length()").value(5));
    }

    private void definirAgora(LocalDateTime agora) {
        Instant instante = agora.atZone(RelogioConfig.FUSO).toInstant();
        relogio.voltarAoNormal();
        relogio.deslocar(Duration.between(Instant.now(), instante));
        if (atendente != null) {
            // O token tem validade: ao avançar o relógio, emite um novo
            tokenAtendente = tokens.gerar(atendente);
        }
    }

    private PedidoAluguel pedido(Automovel automovel, Cliente cliente, StatusPedido status, String retirada,
            String devolucao) {
        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(automovel.getLocadora());
        p.setCliente(cliente);
        p.setAutomovel(automovel);
        p.setRetirada(LocalDateTime.parse(retirada));
        p.setDevolucao(LocalDateTime.parse(devolucao));
        p.setStatus(status);
        p.setCriadoEm(AGORA);
        p.setValorDiaria(automovel.getValorDiaria());
        p.setQuantidadeDiarias(1);
        p.setValorTotal(automovel.getValorDiaria());
        return pedidos.save(p);
    }

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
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

    private static Locadora locadora(String nome, String slug, String cnpj, int intervalo) {
        Locadora l = new Locadora();
        l.setNome(nome);
        l.setSlug(slug);
        l.setCnpj(cnpj);
        l.setCorPrincipal("#1A5FD0");
        l.setEndereco("Rua Teste, 1");
        l.setTelefone("31999990000");
        l.setWhatsapp("31999990000");
        l.setIntervaloEntreAlugueisDias(intervalo);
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

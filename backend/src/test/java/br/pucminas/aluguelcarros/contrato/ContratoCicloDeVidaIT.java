package br.pucminas.aluguelcarros.contrato;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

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

/** Cancelamento, devolução, exclusão de conta, guarda de 5 anos e busca de contratos. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class ContratoCicloDeVidaIT {

    private static final LocalDateTime AGORA = LocalDateTime.parse("2026-12-12T10:00");
    private static final AtomicInteger SEQUENCIA = new AtomicInteger();

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired ContratoRepository contratos;
    @Autowired LimpezaContratos limpeza;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;

    Locadora locadora;
    Locadora outra;
    Automovel carro;
    Automovel carroOutra;
    Cliente ana;
    Cliente beto;
    String tokenAna;
    String tokenDono;
    String tokenAtendente;
    String tokenOutra;

    @BeforeEach
    void criarDados() {
        definirAgora(AGORA);
        locadora = locadoras.save(locadora("Ciclo A", "ciclo-a", "71717171000171"));
        outra = locadoras.save(locadora("Ciclo B", "ciclo-b", "72727272000172"));
        carro = automoveis.save(carro(locadora, "CIC1A23"));
        carroOutra = automoveis.save(carro(outra, "CIC9B87"));
        ana = clientes.save(cliente(locadora, "Ana Souza", "12345678900"));
        // Mesmo CPF em outra locadora: a busca não pode misturar
        beto = clientes.save(cliente(outra, "Ana Souza", "12345678900"));
        tokenAna = tokens.gerar(ana);
        tokenDono = tokens.gerar(funcionario(locadora, "dono@ciclo-a.com", PapelFuncionario.DONO));
        tokenAtendente = tokens.gerar(funcionario(locadora, "atendente@ciclo-a.com", PapelFuncionario.ATENDENTE));
        tokenOutra = tokens.gerar(funcionario(outra, "dono@ciclo-b.com", PapelFuncionario.DONO));
    }

    @AfterEach
    void apagarDados() {
        relogio.voltarAoNormal();
        List<Long> minhas = List.of(locadora.getId(), outra.getId());
        contratos.deleteAll(contratos.findAll().stream().filter(c -> minhas.contains(c.getLocadoraId())).toList());
        pedidos.deleteAll(pedidos.findAll().stream().filter(p -> minhas.contains(p.getLocadora().getId())).toList());
        clientes.deleteAll(clientes.findAll().stream().filter(c -> minhas.contains(c.getLocadora().getId())).toList());
        funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> minhas.contains(f.getLocadora().getId())).toList());
        automoveis.deleteAll(automoveis.findAll().stream().filter(a -> minhas.contains(a.getLocadora().getId())).toList());
        locadoras.deleteAllById(minhas);
    }

    // ---------- cancelamento ----------

    @Test
    void cancelarComContratoAssinadoPeloClienteApagaOContrato() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(locadora, carro, ana, StatusPedido.APROVADO));
        contrato(p, SituacaoContrato.ASSINADO_CLIENTE);

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + p.getId() + "/cancelar"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELADO"));

        assertThat(contratos.findByPedidoId(p.getId())).isEmpty();
    }

    @Test
    void cancelarComContratoCompletoGuardaPorCincoAnos() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(locadora, carro, ana, StatusPedido.APROVADO));
        byte[] pdf = contrato(p, SituacaoContrato.COMPLETO);

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + p.getId() + "/cancelar"), tokenAtendente))
            .andExpect(status().isOk());

        ContratoLocacao c = contratos.findByPedidoId(p.getId()).orElseThrow();
        assertThat(c.getGuardarAte()).isEqualTo(LocalDate.parse("2031-12-12"));
        assertThat(c.getPdfFinal()).isEqualTo(pdf);
    }

    @Test
    void desativarOCarroComContratoEmAndamentoApagaOContrato() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(locadora, carro, ana, StatusPedido.APROVADO));
        contrato(p, SituacaoContrato.AGUARDANDO_CLIENTE);

        mvc.perform(comToken(delete("/api/locadora/automoveis/" + carro.getId()), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ativo").value(false));

        assertThat(pedidos.findById(p.getId()).orElseThrow().getStatus()).isEqualTo(StatusPedido.CANCELADO);
        assertThat(contratos.findByPedidoId(p.getId())).isEmpty();
    }

    // ---------- devolução ----------

    @Test
    void devolucaoComContratoCompletoGuardaCincoAnosDaDevolucaoReal() throws Exception {
        PedidoAluguel p = pedido(locadora, carro, ana, StatusPedido.RETIRADO);
        p.setRetirada(LocalDateTime.parse("2026-12-08T09:00"));
        p.setDevolucao(LocalDateTime.parse("2026-12-10T09:00"));
        p = pedidos.save(p);
        contrato(p, SituacaoContrato.ASSINADO_BALCAO);

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + p.getId() + "/devolucao"), tokenAtendente)
                .contentType(MediaType.APPLICATION_JSON).content("{\"devolucaoReal\":\"2026-12-11T18:00:00\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DEVOLVIDO"));

        assertThat(contratos.findByPedidoId(p.getId()).orElseThrow().getGuardarAte())
            .isEqualTo(LocalDate.parse("2031-12-11"));
    }

    @Test
    void devolucaoSemContratoContinuaFuncionando() throws Exception {
        PedidoAluguel p = pedido(locadora, carro, ana, StatusPedido.RETIRADO);
        p.setRetirada(LocalDateTime.parse("2026-12-08T09:00"));
        p = pedidos.save(p);

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + p.getId() + "/devolucao"), tokenAtendente)
                .contentType(MediaType.APPLICATION_JSON).content("{\"devolucaoReal\":\"2026-12-11T18:00:00\"}"))
            .andExpect(status().isOk());

        assertThat(contratos.findByPedidoId(p.getId())).isEmpty();
    }

    // ---------- exclusão de conta, lista da equipe, busca e download ----------

    @Test
    void exclusaoDeContaGuardaSoOPedidoComContratoCompleto() throws Exception {
        PedidoAluguel comContrato = pedidos.save(devolvido(pedido(locadora, carro, ana, StatusPedido.DEVOLVIDO)));
        byte[] pdf = contrato(comContrato, SituacaoContrato.COMPLETO);
        PedidoAluguel semContrato = pedidos.save(devolvido(pedido(locadora, carro, ana, StatusPedido.DEVOLVIDO)));
        // Cancelado com contrato incompleto (dado antigo): pedido e contrato saem com a conta
        PedidoAluguel incompleto = pedidos.save(pedido(locadora, carro, ana, StatusPedido.CANCELADO));
        contrato(incompleto, SituacaoContrato.ASSINADO_CLIENTE);

        mvc.perform(comToken(delete("/api/cliente/perfil"), tokenAna).contentType(MediaType.APPLICATION_JSON).content("{\"senhaAtual\":\"segredo123\"}")).andExpect(status().isNoContent());

        assertThat(clientes.findById(ana.getId())).isEmpty();
        assertThat(pedidos.findById(comContrato.getId()).orElseThrow().getCliente()).isNull();
        assertThat(pedidos.findById(semContrato.getId())).isEmpty();
        assertThat(pedidos.findById(incompleto.getId())).isEmpty();
        assertThat(contratos.findByPedidoId(incompleto.getId())).isEmpty();

        // A lista da equipe mostra o pedido guardado sem erro 500
        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].id").value(comContrato.getId()))
            .andExpect(jsonPath("$.content[0].clienteNome").value("Ana Souza (conta excluída)"))
            .andExpect(jsonPath("$.content[0].clienteCpf").value("12345678900"))
            .andExpect(jsonPath("$.content[0].clienteCelular").doesNotExist())
            .andExpect(jsonPath("$.content[0].situacaoCliente").doesNotExist())
            .andExpect(jsonPath("$.content[0].situacaoContrato").value("COMPLETO"));

        // A busca pelo CPF (com pontuação) acha o contrato
        mvc.perform(comToken(get("/api/locadora/contratos").param("busca", "123.456.789-00"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].pedidoId").value(comContrato.getId()))
            .andExpect(jsonPath("$.content[0].situacao").value("COMPLETO"))
            .andExpect(jsonPath("$.content[0].clienteNome").value("Ana Souza"))
            .andExpect(jsonPath("$.content[0].contaExcluida").value(true))
            .andExpect(jsonPath("$.content[0].placa").value("CIC1A23"))
            .andExpect(jsonPath("$.content[0].carro").value("Chevrolet Onix"))
            .andExpect(jsonPath("$.content[0].hashFinal").value(ContratoService.sha256(pdf)));

        MvcResult baixado = mvc.perform(comToken(
                get("/api/locadora/pedidos/" + comContrato.getId() + "/contrato").param("versao", "final"), tokenAtendente))
            .andExpect(status().isOk()).andReturn();
        assertThat(baixado.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(baixado.getResponse().getContentAsByteArray()).isEqualTo(pdf);
    }

    @Test
    void exclusaoDeContaContinuaRecusandoAluguelEmAndamento() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(locadora, carro, ana, StatusPedido.APROVADO));
        contrato(p, SituacaoContrato.COMPLETO);

        mvc.perform(comToken(delete("/api/cliente/perfil"), tokenAna).contentType(MediaType.APPLICATION_JSON).content("{\"senhaAtual\":\"segredo123\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Você tem um aluguel em andamento"));
        assertThat(pedidos.findById(p.getId()).orElseThrow().getCliente()).isNotNull();
    }

    // ---------- limpeza dos 5 anos ----------

    @Test
    void limpezaApagaContratoVencidoEOPedidoOrfao() throws Exception {
        PedidoAluguel orfao = devolvido(pedido(locadora, carro, null, StatusPedido.DEVOLVIDO));
        orfao = pedidos.save(orfao);
        contrato(orfao, SituacaoContrato.COMPLETO, "Ana Souza", "12345678900", LocalDate.parse("2031-12-12"));
        PedidoAluguel doCliente = pedidos.save(devolvido(pedido(locadora, carro, ana, StatusPedido.DEVOLVIDO)));
        contrato(doCliente, SituacaoContrato.COMPLETO, "Ana Souza", "12345678900", LocalDate.parse("2031-12-12"));
        PedidoAluguel semData = pedidos.save(devolvido(pedido(locadora, carro, ana, StatusPedido.DEVOLVIDO)));
        contrato(semData, SituacaoContrato.ASSINADO_BALCAO);

        // No último dia da guarda nada é apagado
        definirAgora(LocalDateTime.parse("2031-12-12T23:00"));
        limpeza.limpar();
        assertThat(contratos.findByPedidoId(orfao.getId())).isPresent();
        assertThat(contratos.findByPedidoId(doCliente.getId())).isPresent();

        // 5 anos e 1 dia depois: os contratos vencidos somem; o pedido órfão também, o do cliente fica
        definirAgora(AGORA.plusYears(5).plusDays(1));
        limpeza.limpar();
        assertThat(contratos.findByPedidoId(orfao.getId())).isEmpty();
        assertThat(pedidos.findById(orfao.getId())).isEmpty();
        assertThat(contratos.findByPedidoId(doCliente.getId())).isEmpty();
        assertThat(pedidos.findById(doCliente.getId())).isPresent();
        // Contrato sem data de guarda não é tocado
        assertThat(contratos.findByPedidoId(semData.getId())).isPresent();
    }

    @Test
    void devolucaoApagaContratoIncompleto() throws Exception {
        PedidoAluguel p = pedido(locadora, carro, ana, StatusPedido.RETIRADO);
        p.setRetirada(LocalDateTime.parse("2026-12-08T09:00"));
        p = pedidos.save(p);
        contrato(p, SituacaoContrato.ASSINADO_CLIENTE);

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + p.getId() + "/devolucao"), tokenAtendente)
                .contentType(MediaType.APPLICATION_JSON).content("{\"devolucaoReal\":\"2026-12-11T18:00:00\"}"))
            .andExpect(status().isOk());

        assertThat(contratos.findByPedidoId(p.getId())).isEmpty();
    }

    @Test
    void limpezaApagaContratoIncompletoDePedidoEncerrado() throws Exception {
        PedidoAluguel retirado = pedidos.save(pedido(locadora, carro, ana, StatusPedido.RETIRADO));
        contrato(retirado, SituacaoContrato.AGUARDANDO_CLIENTE);
        PedidoAluguel devolvido = pedidos.save(devolvido(pedido(locadora, carro, ana, StatusPedido.DEVOLVIDO)));
        contrato(devolvido, SituacaoContrato.ASSINADO_CLIENTE);
        PedidoAluguel cancelado = pedidos.save(pedido(locadora, carro, ana, StatusPedido.CANCELADO));
        contrato(cancelado, SituacaoContrato.AGUARDANDO_CLIENTE);
        PedidoAluguel aprovado = pedidos.save(pedido(locadora, carro, ana, StatusPedido.APROVADO));
        contrato(aprovado, SituacaoContrato.ASSINADO_CLIENTE);
        PedidoAluguel completo = pedidos.save(devolvido(pedido(locadora, carro, ana, StatusPedido.DEVOLVIDO)));
        contrato(completo, SituacaoContrato.COMPLETO);

        limpeza.limpar();

        assertThat(contratos.findByPedidoId(retirado.getId())).isEmpty();
        assertThat(contratos.findByPedidoId(devolvido.getId())).isEmpty();
        assertThat(contratos.findByPedidoId(cancelado.getId())).isEmpty();
        // Pedido ainda aprovado: o contrato está em andamento; o completo fica guardado
        assertThat(contratos.findByPedidoId(aprovado.getId())).isPresent();
        assertThat(contratos.findByPedidoId(completo.getId())).isPresent();
        // Os pedidos não são apagados
        assertThat(pedidos.findById(retirado.getId())).isPresent();
    }

    // ---------- busca ----------

    @Test
    void buscaAchaPorNumeroNomePlacaESoContratosCompletosDaLocadora() throws Exception {
        PedidoAluguel completo = pedidos.save(pedido(locadora, carro, ana, StatusPedido.APROVADO));
        contrato(completo, SituacaoContrato.COMPLETO);
        PedidoAluguel balcao = pedido(locadora, carro, ana, StatusPedido.APROVADO);
        balcao.setRetirada(LocalDateTime.parse("2026-12-20T09:00"));
        balcao.setDevolucao(LocalDateTime.parse("2026-12-22T09:00"));
        balcao = pedidos.save(balcao);
        contrato(balcao, SituacaoContrato.ASSINADO_BALCAO);
        PedidoAluguel emAndamento = pedidos.save(pedido(locadora, carro, ana, StatusPedido.APROVADO));
        contrato(emAndamento, SituacaoContrato.ASSINADO_CLIENTE);
        PedidoAluguel daOutra = pedidos.save(pedido(outra, carroOutra, beto, StatusPedido.APROVADO));
        contrato(daOutra, SituacaoContrato.COMPLETO);

        // Sem busca: só os completos e do balcão, retirada mais recente primeiro
        mvc.perform(comToken(get("/api/locadora/contratos"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.content[0].pedidoId").value(balcao.getId()))
            .andExpect(jsonPath("$.content[0].situacao").value("ASSINADO_BALCAO"))
            .andExpect(jsonPath("$.content[0].contaExcluida").value(false))
            .andExpect(jsonPath("$.content[1].pedidoId").value(completo.getId()))
            .andExpect(jsonPath("$.page.size").value(20));

        mvc.perform(comToken(get("/api/locadora/contratos").param("busca", String.valueOf(completo.getId())), tokenAtendente))
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].pedidoId").value(completo.getId()));
        mvc.perform(comToken(get("/api/locadora/contratos").param("busca", "ana sou"), tokenAtendente))
            .andExpect(jsonPath("$.content.length()").value(2));
        mvc.perform(comToken(get("/api/locadora/contratos").param("busca", "cic1a23"), tokenAtendente))
            .andExpect(jsonPath("$.content.length()").value(2));
        mvc.perform(comToken(get("/api/locadora/contratos").param("busca", "Maria"), tokenAtendente))
            .andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(comToken(get("/api/locadora/contratos").param("busca", String.valueOf(emAndamento.getId())), tokenAtendente))
            .andExpect(jsonPath("$.content.length()").value(0));

        // Outra locadora não vê os contratos desta, nem pelo número do pedido
        mvc.perform(comToken(get("/api/locadora/contratos").param("busca", "12345678900"), tokenOutra))
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].pedidoId").value(daOutra.getId()));
        mvc.perform(comToken(get("/api/locadora/contratos").param("busca", String.valueOf(completo.getId())), tokenOutra))
            .andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(comToken(get("/api/locadora/contratos"), tokenOutra))
            .andExpect(jsonPath("$.content[*].pedidoId", hasItem(daOutra.getId().intValue())))
            .andExpect(jsonPath("$.content.length()").value(1));

        // Cliente não acessa a busca da equipe
        mvc.perform(comToken(get("/api/locadora/contratos"), tokenAna)).andExpect(status().isForbidden());
    }

    // ---------- apoio ----------

    // Grava direto um contrato na situação pedida; devolve o PDF final (quando há)
    private byte[] contrato(PedidoAluguel p, SituacaoContrato situacao) {
        Cliente c = p.getCliente();
        return contrato(p, situacao, c == null ? null : c.getNome(), c == null ? null : c.getCpf(), null);
    }

    private byte[] contrato(PedidoAluguel p, SituacaoContrato situacao, String nome, String cpf, LocalDate guardarAte) {
        ContratoLocacao c = new ContratoLocacao(p, p.getLocadora().getId(), "CVT" + SEQUENCIA.incrementAndGet());
        c.setSituacao(situacao);
        c.setHashGerado("a".repeat(64));
        if (situacao == SituacaoContrato.AGUARDANDO_CLIENTE || situacao == SituacaoContrato.ASSINADO_CLIENTE) {
            c.setPdfGerado("%PDF-gerado".getBytes(StandardCharsets.US_ASCII));
        }
        if (situacao == SituacaoContrato.ASSINADO_CLIENTE) {
            c.setPdfCliente("%PDF-cliente".getBytes(StandardCharsets.US_ASCII));
        }
        byte[] pdf = null;
        if (situacao == SituacaoContrato.COMPLETO) {
            pdf = ("%PDF-final-" + p.getId()).getBytes(StandardCharsets.US_ASCII);
            c.setPdfFinal(pdf);
            c.setHashFinal(ContratoService.sha256(pdf));
        }
        if (situacao == SituacaoContrato.COMPLETO || situacao == SituacaoContrato.ASSINADO_BALCAO) {
            c.setClienteNome(nome);
            c.setClienteCpf(cpf);
        }
        c.setGuardarAte(guardarAte);
        contratos.save(c);
        return pdf;
    }

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B comToken(B requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token);
    }

    private void definirAgora(LocalDateTime agora) {
        Instant instante = agora.atZone(RelogioConfig.FUSO).toInstant();
        relogio.voltarAoNormal();
        relogio.deslocar(Duration.between(Instant.now(), instante));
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
        l.setIntervaloEntreAlugueisDias(1);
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
        a.setValorDiaria(new BigDecimal("200.00"));
        a.setAtivo(true);
        a.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH));
        return a;
    }

    private Cliente cliente(Locadora l, String nome, String cpf) {
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setCpf(cpf);
        c.setCelular("31988887777");
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(l);
        return c;
    }

    private Funcionario funcionario(Locadora l, String email, PapelFuncionario papel) {
        Funcionario f = new Funcionario();
        f.setNome(papel.name());
        f.setEmail(email);
        f.setPapel(papel);
        f.setSenha(encoder.encode("segredo123"));
        f.setLocadora(l);
        return funcionarios.save(f);
    }

    private static PedidoAluguel pedido(Locadora l, Automovel a, Cliente cliente, StatusPedido status) {
        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(l);
        p.setCliente(cliente);
        p.setAutomovel(a);
        p.setRetirada(LocalDateTime.parse("2026-12-12T09:00"));
        p.setDevolucao(LocalDateTime.parse("2026-12-14T09:00"));
        p.setStatus(status);
        p.setCriadoEm(LocalDateTime.parse("2026-11-24T10:00"));
        p.setValorDiaria(new BigDecimal("200.00"));
        p.setQuantidadeDiarias(2);
        p.setValorTotal(new BigDecimal("400.00"));
        return p;
    }

    private static PedidoAluguel devolvido(PedidoAluguel p) {
        p.setRetirada(LocalDateTime.parse("2026-12-01T09:00"));
        p.setDevolucao(LocalDateTime.parse("2026-12-03T09:00"));
        p.setDevolucaoReal(LocalDateTime.parse("2026-12-03T09:00"));
        return p;
    }
}

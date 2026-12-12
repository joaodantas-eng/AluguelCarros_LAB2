package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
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
import jakarta.persistence.EntityManagerFactory;

/**
 * Tarefa 4 da revisão geral: filtros e contagem de clientes, busca de pedidos, documentos exigidos no pedido,
 * devolvido antigo fora da vitrine, trava otimista da locadora, agenda com datas absurdas e erros em português.
 * Sem @Transactional de propósito (o teste de consultas precisa ver os comandos SQL de verdade).
 * "Agora" é 10/12/2026 às 10h.
 */
@SpringBootTest(properties = {"spring.jpa.properties.hibernate.generate_statistics=true",
        "aluguelcarros.seguranca.cache-locadora-ativa-segundos=3600"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class ConsultasDaEquipeIT {

    private static final LocalDateTime AGORA = LocalDateTime.parse("2026-12-10T10:00");

    @Autowired MockMvc mvc;
    @Autowired EntityManagerFactory fabrica;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;

    Locadora locadora;
    Locadora outra;
    String token;
    Automovel carro;
    Cliente ana;
    Cliente bruno;
    Cliente carla;
    int proximaFrota;

    @BeforeEach
    void criarDados() {
        relogio.deslocar(Duration.between(Instant.now(), AGORA.atZone(RelogioConfig.FUSO).toInstant()));
        locadora = locadora("Consultas Teste", "consultas-teste", "78888888000177");
        outra = locadora("Consultas Outra", "consultas-outra", "78888888000258");
        token = tokens.gerar(funcionario(locadora, "dono@consultas-teste.com"));
        proximaFrota = 1;
        carro = carro(locadora, EnumSet.of(DocumentoExigido.CNH, DocumentoExigido.COMPROVANTE_RESIDENCIA));
        ana = cliente(locadora, "Ana Souza", "11111111111", "31911112222", SituacaoCliente.APROVADO);
        bruno = cliente(locadora, "Bruno Álvares", "22222222222", "31933334444", SituacaoCliente.AGUARDANDO);
        carla = cliente(locadora, "Carla Souza", "11122233344", "11955556666", SituacaoCliente.BLOQUEADO);
        cliente(outra, "Ana de Outra", "11199999999", "31900000000", SituacaoCliente.APROVADO);
    }

    @AfterEach
    void apagarDados() {
        relogio.voltarAoNormal();
        for (Locadora l : List.of(locadora, outra)) {
            Long id = l.getId();
            pedidos.deleteAll(pedidos.findAll().stream().filter(p -> p.getLocadora().getId().equals(id)).toList());
            clientes.deleteAll(clientes.findAll().stream().filter(c -> c.getLocadora().getId().equals(id)).toList());
            funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> f.getLocadora().getId().equals(id)).toList());
            automoveis.deleteAll(automoveis.findAll().stream().filter(a -> a.getLocadora().getId().equals(id)).toList());
            locadoras.deleteById(id);
        }
    }

    // ===================== CLIENTES =====================

    @Test
    void clientesFiltramPorSituacao() throws Exception {
        mvc.perform(clientes("situacao", "BLOQUEADO"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].nome").value("Carla Souza"));
        mvc.perform(clientes("situacao", "AGUARDANDO"))
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].nome").value("Bruno Álvares"));
        mvc.perform(clientes("situacao", "APROVADO"))
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].nome").value("Ana Souza"));
        mvc.perform(clientes("situacao", "QUALQUER"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Valor inválido para o campo situacao"));
    }

    @Test
    void buscaDeClienteAchaNomeSemCaixaECpfECelularPeloComeco() throws Exception {
        mvc.perform(clientes("busca", "souza"))
            .andExpect(jsonPath("$.page.totalElements").value(2));
        mvc.perform(clientes("busca", "  ÁLV"))
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].nome").value("Bruno Álvares"));
        // CPF: começa com, com ou sem pontuação
        mvc.perform(clientes("busca", "111"))
            .andExpect(jsonPath("$.page.totalElements").value(2));
        mvc.perform(clientes("busca", "111.222"))
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].nome").value("Carla Souza"));
        // Celular: começa com o DDD e o número
        mvc.perform(clientes("busca", "(11) 95555"))
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].nome").value("Carla Souza"));
        // O meio do CPF não conta (só o começo)
        mvc.perform(clientes("busca", "2222222"))
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].nome").value("Bruno Álvares"));
        mvc.perform(clientes("busca", "112"))
            .andExpect(jsonPath("$.page.totalElements").value(0));
        // Caracteres do LIKE valem como texto comum
        mvc.perform(clientes("busca", "%")).andExpect(jsonPath("$.page.totalElements").value(0));
        mvc.perform(clientes("busca", "_")).andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void buscaDeClienteCombinaComSituacaoENuncaTrazOutraLocadora() throws Exception {
        mvc.perform(get("/api/locadora/clientes").param("busca", "souza").param("situacao", "APROVADO")
                .header("Authorization", "Bearer " + token))
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].nome").value("Ana Souza"));
        mvc.perform(clientes("busca", "outra")).andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void contagemDePedidosDaPaginaSaiEmUmaConsultaSoENaoPorLinha() throws Exception {
        pedido(carro, ana, StatusPedido.DEVOLVIDO, "2026-11-01T09:00", "2026-11-02T09:00", "2026-11-02T09:00");
        pedido(carro, ana, StatusPedido.CANCELADO, "2026-11-10T09:00", "2026-11-11T09:00", null);
        pedido(carro, bruno, StatusPedido.EM_ANALISE, "2026-12-20T09:00", "2026-12-21T09:00", null);

        mvc.perform(clientes("size", "20"))
            .andExpect(jsonPath("$.content[0].nome").value("Ana Souza"))
            .andExpect(jsonPath("$.content[0].quantidadePedidos").value(2))
            .andExpect(jsonPath("$.content[1].nome").value("Bruno Álvares"))
            .andExpect(jsonPath("$.content[1].quantidadePedidos").value(1))
            .andExpect(jsonPath("$.content[2].nome").value("Carla Souza"))
            .andExpect(jsonPath("$.content[2].quantidadePedidos").value(0));

        long comandos = comandosDe(() -> {
            try {
                mvc.perform(clientes("size", "20")).andExpect(status().isOk());
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        // página + total + contagem agrupada; nunca uma contagem por cliente. A validação da sessão e da locadora
        // não entram na conta dos clientes (cache)
        assertThat(comandos).isLessThanOrEqualTo(5);
    }

    // ===================== PEDIDOS: BUSCA =====================

    @Test
    void pedidosBuscamPeloNomeOuCpfDoClienteSemMisturarLocadoras() throws Exception {
        pedido(carro, ana, StatusPedido.EM_ANALISE, "2026-12-20T09:00", "2026-12-21T09:00", null);
        pedido(carro, bruno, StatusPedido.APROVADO, "2026-12-22T09:00", "2026-12-23T09:00", null);
        pedido(carro, carla, StatusPedido.EM_ANALISE, "2026-12-24T09:00", "2026-12-25T09:00", null);

        mvc.perform(pedidos("busca", "SOUZA"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page.totalElements").value(2));
        mvc.perform(pedidos("busca", "222.222"))
            .andExpect(jsonPath("$.page.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].clienteNome").value("Bruno Álvares"));
        mvc.perform(pedidos("busca", "outra")).andExpect(jsonPath("$.page.totalElements").value(0));
        // Combina com o status
        mvc.perform(get("/api/locadora/pedidos").param("busca", "souza").param("status", "EM_ANALISE")
                .header("Authorization", "Bearer " + token))
            .andExpect(jsonPath("$.page.totalElements").value(2));
        mvc.perform(get("/api/locadora/pedidos").param("busca", "bruno").param("status", "EM_ANALISE")
                .header("Authorization", "Bearer " + token))
            .andExpect(jsonPath("$.page.totalElements").value(0));
        // Sem busca, tudo continua como antes
        mvc.perform(get("/api/locadora/pedidos").header("Authorization", "Bearer " + token))
            .andExpect(jsonPath("$.page.totalElements").value(3));
    }

    @Test
    void numeroDoPedidoContinuaValendoNoLugarDaBusca() throws Exception {
        PedidoAluguel p = pedido(carro, ana, StatusPedido.EM_ANALISE, "2026-12-20T09:00", "2026-12-21T09:00", null);
        mvc.perform(get("/api/locadora/pedidos").param("numero", String.valueOf(p.getId())).param("busca", "zzz")
                .header("Authorization", "Bearer " + token))
            .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    // ===================== PEDIDOS: DOCUMENTOS DO CARRO =====================

    @Test
    void pedidoDaEquipeTrazOsDocumentosExigidosDoCarro() throws Exception {
        pedido(carro, ana, StatusPedido.EM_ANALISE, "2026-12-20T09:00", "2026-12-21T09:00", null);
        Automovel livre = carro(locadora, EnumSet.noneOf(DocumentoExigido.class));
        pedido(livre, bruno, StatusPedido.EM_ANALISE, "2026-12-20T09:00", "2026-12-21T09:00", null);

        mvc.perform(pedidos("status", "EM_ANALISE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].documentosExigidos[0]").value("CNH"))
            .andExpect(jsonPath("$.content[0].documentosExigidos[1]").value("COMPROVANTE_RESIDENCIA"))
            .andExpect(jsonPath("$.content[1].documentosExigidos").isEmpty());
    }

    // ===================== VITRINE: DEVOLVIDO ANTIGO =====================

    @Test
    void consultaDeOcupantesSoTrazDevolvidoRecente() {
        PedidoAluguel antigo = pedido(carro, ana, StatusPedido.DEVOLVIDO, "2026-11-01T09:00", "2026-11-02T09:00",
                "2026-12-09T23:59");
        PedidoAluguel recente = pedido(carro, bruno, StatusPedido.DEVOLVIDO, "2026-12-01T09:00", "2026-12-02T09:00",
                "2026-12-10T08:00");
        PedidoAluguel ativo = pedido(carro, carla, StatusPedido.APROVADO, "2026-12-20T09:00", "2026-12-21T09:00", null);
        pedido(carro, ana, StatusPedido.CANCELADO, "2026-12-26T09:00", "2026-12-27T09:00", null);

        // Intervalo de 1 dia: quem devolveu antes de hoje (00h) já não segura o carro
        List<PedidoAluguel> achados = pedidos.ocupantesDoCarro(carro.getId(),
                EnumSet.of(StatusPedido.EM_ANALISE, StatusPedido.APROVADO, StatusPedido.RETIRADO),
                StatusPedido.DEVOLVIDO, LocalDateTime.parse("2026-12-10T00:00"));
        assertThat(achados).extracting(PedidoAluguel::getId).containsExactlyInAnyOrder(recente.getId(), ativo.getId())
                .doesNotContain(antigo.getId());
    }

    @Test
    void vitrineSoSegurAoCarroQuemDevolveuDentroDoIntervalo() throws Exception {
        pedido(carro, ana, StatusPedido.DEVOLVIDO, "2026-12-08T09:00", "2026-12-09T09:00", "2026-12-09T09:00");
        // Devolvido ontem com intervalo de 1 dia: já está livre hoje
        mvc.perform(get("/api/l/consultas-teste/automoveis/" + carro.getId())
                .param("retirada", "2026-12-10T12:00").param("devolucao", "2026-12-11T12:00"))
            .andExpect(jsonPath("$.livre").value(true));

        pedido(carro, bruno, StatusPedido.DEVOLVIDO, "2026-12-09T09:00", "2026-12-10T08:00", "2026-12-10T08:00");
        // Devolvido hoje: segura até amanhã
        mvc.perform(get("/api/l/consultas-teste/automoveis/" + carro.getId())
                .param("retirada", "2026-12-10T12:00").param("devolucao", "2026-12-11T12:00"))
            .andExpect(jsonPath("$.livre").value(false))
            .andExpect(jsonPath("$.livreAPartirDe").value("2026-12-11"));
        mvc.perform(get("/api/l/consultas-teste/automoveis")
                .param("retirada", "2026-12-10T12:00").param("devolucao", "2026-12-11T12:00"))
            .andExpect(jsonPath("$[0].livre").value(false));
    }

    // ===================== LOCADORA: TRAVA OTIMISTA =====================

    @Test
    void salvarLocadoraDesatualizadaFalhaPorVersao() {
        Locadora lida = locadoras.findById(locadora.getId()).orElseThrow();
        Locadora desatualizada = locadoras.findById(locadora.getId()).orElseThrow();
        lida.setNome("Primeira pessoa");
        locadoras.saveAndFlush(lida);

        desatualizada.setNome("Segunda pessoa");
        assertThatThrownBy(() -> locadoras.saveAndFlush(desatualizada))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(locadoras.findById(locadora.getId()).orElseThrow().getNome()).isEqualTo("Primeira pessoa");
    }

    // ===================== AGENDA =====================

    @Test
    void agendaRecusaDataForaDe2000A2100EDiasForaDe1A62() throws Exception {
        for (String inicio : List.of("1999-12-31", "2101-01-01", "+999999999-01-01")) {
            mvc.perform(agenda(inicio, 14))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(agenda("1999-12-31", 14))
            .andExpect(jsonPath("$.mensagem").value("Escolha uma data entre 2000 e 2100."));
        mvc.perform(agenda("2026-12-08", 0))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Escolha uma data entre 2000 e 2100."));
        mvc.perform(agenda("2026-12-08", 63))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Escolha uma data entre 2000 e 2100."));
        mvc.perform(agenda("2026-12-08", Integer.MAX_VALUE))
            .andExpect(status().isBadRequest());
        mvc.perform(agenda("2000-01-01", 14)).andExpect(status().isOk());
        mvc.perform(agenda("2100-12-01", 14)).andExpect(status().isOk());
    }

    // ===================== ERROS EM PORTUGUÊS =====================

    @Test
    void parametroFaltandoMetodoErradoEFormatoNaoAceitoSaemEmPortugues() throws Exception {
        // Parâmetro obrigatório ausente
        mvc.perform(get("/api/locadora/relatorio").param("mes", "12")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Falta a informação: ano."));
        // Método que o endereço não aceita
        mvc.perform(post("/api/locadora/agenda").header("Authorization", "Bearer " + token))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath("$.mensagem").value("Essa ação não existe neste endereço."));
        // Corpo em formato que a API não lê
        mvc.perform(post("/api/locadora/equipe").contentType(MediaType.TEXT_PLAIN).content("oi")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isUnsupportedMediaType())
            .andExpect(jsonPath("$.mensagem").value("Formato de envio não aceito."));
    }

    // ===================== APOIO =====================

    private MockHttpServletRequestBuilder clientes(String parametro, String valor) {
        return get("/api/locadora/clientes").param(parametro, valor).header("Authorization", "Bearer " + token);
    }

    private MockHttpServletRequestBuilder pedidos(String parametro, String valor) {
        return get("/api/locadora/pedidos").param(parametro, valor).header("Authorization", "Bearer " + token);
    }

    private MockHttpServletRequestBuilder agenda(String inicio, int dias) {
        return get("/api/locadora/agenda").param("inicio", inicio).param("dias", String.valueOf(dias))
                .header("Authorization", "Bearer " + token);
    }

    private long comandosDe(Runnable chamada) {
        Statistics estatisticas = fabrica.unwrap(SessionFactory.class).getStatistics();
        estatisticas.clear();
        chamada.run();
        return estatisticas.getPrepareStatementCount();
    }

    private Locadora locadora(String nome, String slug, String cnpj) {
        Locadora l = new Locadora();
        l.setNome(nome);
        l.setSlug(slug);
        l.setCnpj(cnpj);
        l.setCorPrincipal("#1A5FD0");
        l.setEndereco("Rua Teste, 1");
        l.setTelefone("31999990000");
        l.setWhatsapp("31999990000");
        l.setIntervaloEntreAlugueisDias(1);
        return locadoras.save(l);
    }

    private Funcionario funcionario(Locadora l, String email) {
        Funcionario f = new Funcionario();
        f.setNome("Dono");
        f.setEmail(email);
        f.setPapel(PapelFuncionario.DONO);
        f.setSenha(encoder.encode("segredo123"));
        f.setLocadora(l);
        return funcionarios.save(f);
    }

    private Cliente cliente(Locadora l, String nome, String cpf, String celular, SituacaoCliente situacao) {
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setCpf(cpf);
        c.setCelular(celular);
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(l);
        c.setSituacao(situacao);
        return clientes.save(c);
    }

    private Automovel carro(Locadora l, EnumSet<DocumentoExigido> documentos) {
        int frota = proximaFrota++;
        Automovel a = new Automovel();
        a.setLocadora(l);
        a.setMarca("GM - Chevrolet");
        a.setModelo("ONIX HATCH 1.0");
        a.setAno(2024);
        a.setCor("Branco");
        a.setPlaca("CON" + String.format("%04d", frota));
        a.setNumeroFrota(frota);
        a.setCategoria(Categoria.values()[frota % Categoria.values().length]);
        a.setCambio(Cambio.MANUAL);
        a.setLugares(5);
        a.setMalas(2);
        a.setValorDiaria(new BigDecimal("100.00"));
        a.setAtivo(true);
        a.setDocumentosExigidos(documentos);
        a.setItensIncluidos(new ArrayList<>(List.of("Seguro")));
        return automoveis.save(a);
    }

    private PedidoAluguel pedido(Automovel c, Cliente cliente, StatusPedido status, String retirada,
            String devolucao, String devolucaoReal) {
        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(c.getLocadora());
        p.setCliente(cliente);
        p.setAutomovel(c);
        p.setRetirada(LocalDateTime.parse(retirada));
        p.setDevolucao(LocalDateTime.parse(devolucao));
        if (devolucaoReal != null) p.setDevolucaoReal(LocalDateTime.parse(devolucaoReal));
        p.setStatus(status);
        p.setCriadoEm(LocalDateTime.parse("2026-11-01T10:00"));
        p.setValorDiaria(c.getValorDiaria());
        p.setQuantidadeDiarias(1);
        p.setValorTotal(new BigDecimal("100.00"));
        return pedidos.save(p);
    }
}

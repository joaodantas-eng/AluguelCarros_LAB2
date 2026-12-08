package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.BloqueioAutomovel;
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
import jakarta.persistence.EntityManagerFactory;

/**
 * Agenda da frota (dono e atendente). Sem @Transactional de propósito: o teste de consultas
 * precisa ver os comandos SQL de verdade, sem o cache da sessão do teste.
 * "Agora" é 10/12/2026 às 10h; o período padrão dos testes vai de 08/12 a 21/12 (14 dias).
 */
@SpringBootTest(properties = {"spring.jpa.properties.hibernate.generate_statistics=true",
        "aluguelcarros.seguranca.cache-locadora-ativa-segundos=3600"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class AgendaIT {

    private static final LocalDateTime AGORA = LocalDateTime.parse("2026-12-10T10:00");

    @Autowired MockMvc mvc;
    @Autowired EntityManagerFactory fabrica;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired BloqueioRepository bloqueios;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;

    Locadora locadora;
    Locadora outra;
    Funcionario dono;
    String tokenDono;
    String tokenAtendente;
    int proximaFrota;

    @BeforeEach
    void criarDados() {
        relogio.deslocar(Duration.between(Instant.now(), AGORA.atZone(RelogioConfig.FUSO).toInstant()));
        locadora = locadora("Agenda Teste", "agenda-teste", "77777777000177");
        outra = locadora("Agenda Outra", "agenda-outra", "77777777000258");
        dono = funcionario(locadora, "dono@agenda-teste.com", PapelFuncionario.DONO);
        tokenDono = tokens.gerar(dono);
        tokenAtendente = tokens.gerar(funcionario(locadora, "atendente@agenda-teste.com", PapelFuncionario.ATENDENTE));
        proximaFrota = 1;
    }

    @AfterEach
    void apagarDados() {
        relogio.voltarAoNormal();
        List<Long> minhas = List.of(locadora.getId(), outra.getId());
        List<Long> carros = automoveis.findAll().stream().filter(a -> minhas.contains(a.getLocadora().getId()))
                .map(Automovel::getId).toList();
        // Primeiro os bloqueios (apontam para carros e equipe). O carro é preguiçoso: compara só o id
        bloqueios.deleteAll(bloqueios.findAll().stream()
                .filter(b -> carros.contains(b.getAutomovel().getId())).toList());
        for (Locadora l : List.of(locadora, outra)) {
            Long id = l.getId();
            pedidos.deleteAll(pedidos.findAll().stream().filter(p -> p.getLocadora().getId().equals(id)).toList());
            clientes.deleteAll(clientes.findAll().stream().filter(c -> c.getLocadora().getId().equals(id)).toList());
            funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> f.getLocadora().getId().equals(id)).toList());
            automoveis.deleteAll(automoveis.findAll().stream().filter(a -> a.getLocadora().getId().equals(id)).toList());
            locadoras.deleteById(id);
        }
    }

    @Test
    void trazOsCarrosAtivosComNomeFrotaEPlacaEOPeriodo() throws Exception {
        Automovel carro = carro(locadora, true);

        mvc.perform(agenda(tokenDono, "2026-12-08", 14))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.inicio").value("2026-12-08"))
            .andExpect(jsonPath("$.dias").value(14))
            .andExpect(jsonPath("$.carros.length()").value(1))
            .andExpect(jsonPath("$.carros[0].automovelId").value(carro.getId()))
            .andExpect(jsonPath("$.carros[0].carro").value("Chevrolet Onix"))
            .andExpect(jsonPath("$.carros[0].numeroFrota").value(carro.getNumeroFrota()))
            .andExpect(jsonPath("$.carros[0].placa").value(carro.getPlaca()))
            .andExpect(jsonPath("$.carros[0].faixas.length()").value(0));
    }

    @Test
    void pedidoQueCruzaAsBordasECortadoEAparece() throws Exception {
        Automovel carro = carro(locadora, true);
        PedidoAluguel antes = pedido(carro, StatusPedido.APROVADO, "2026-12-05T09:00", "2026-12-09T09:00", null);
        PedidoAluguel depois = pedido(carro, StatusPedido.EM_ANALISE, "2026-12-19T09:00", "2026-12-26T09:00", null);

        mvc.perform(agenda(tokenDono, "2026-12-08", 14))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.carros[0].faixas.length()").value(2))
            .andExpect(jsonPath("$.carros[0].faixas[0].tipo").value("PEDIDO"))
            .andExpect(jsonPath("$.carros[0].faixas[0].pedidoId").value(antes.getId()))
            .andExpect(jsonPath("$.carros[0].faixas[0].status").value("APROVADO"))
            .andExpect(jsonPath("$.carros[0].faixas[0].cliente").value(antes.getCliente().getNome()))
            .andExpect(jsonPath("$.carros[0].faixas[0].inicio").value("2026-12-08"))
            .andExpect(jsonPath("$.carros[0].faixas[0].fim").value("2026-12-09"))
            .andExpect(jsonPath("$.carros[0].faixas[0].atrasado").value(false))
            .andExpect(jsonPath("$.carros[0].faixas[1].pedidoId").value(depois.getId()))
            .andExpect(jsonPath("$.carros[0].faixas[1].status").value("EM_ANALISE"))
            .andExpect(jsonPath("$.carros[0].faixas[1].inicio").value("2026-12-19"))
            .andExpect(jsonPath("$.carros[0].faixas[1].fim").value("2026-12-21"));
    }

    @Test
    void pedidoQueCobreOPeriodoInteiroAparece() throws Exception {
        Automovel carro = carro(locadora, true);
        pedido(carro, StatusPedido.APROVADO, "2026-12-01T09:00", "2026-12-31T09:00", null);

        mvc.perform(agenda(tokenDono, "2026-12-08", 14))
            .andExpect(jsonPath("$.carros[0].faixas.length()").value(1))
            .andExpect(jsonPath("$.carros[0].faixas[0].inicio").value("2026-12-08"))
            .andExpect(jsonPath("$.carros[0].faixas[0].fim").value("2026-12-21"));
    }

    @Test
    void retiradoAtrasadoVaiAteHojeComAtrasado() throws Exception {
        Automovel atrasado = carro(locadora, true);
        pedido(atrasado, StatusPedido.RETIRADO, "2026-12-03T09:00", "2026-12-06T09:00", null);
        Automovel emDia = carro(locadora, true);
        pedido(emDia, StatusPedido.RETIRADO, "2026-12-09T09:00", "2026-12-12T09:00", null);

        mvc.perform(agenda(tokenDono, "2026-12-08", 14))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.carros[0].faixas.length()").value(1))
            .andExpect(jsonPath("$.carros[0].faixas[0].status").value("RETIRADO"))
            .andExpect(jsonPath("$.carros[0].faixas[0].inicio").value("2026-12-08"))
            .andExpect(jsonPath("$.carros[0].faixas[0].fim").value("2026-12-10"))
            .andExpect(jsonPath("$.carros[0].faixas[0].atrasado").value(true))
            .andExpect(jsonPath("$.carros[1].faixas[0].fim").value("2026-12-12"))
            .andExpect(jsonPath("$.carros[1].faixas[0].atrasado").value(false));
    }

    @Test
    void devolvidoUsaADevolucaoRealEOsOutrosStatusNaoEntram() throws Exception {
        Automovel carro = carro(locadora, true);
        PedidoAluguel devolvido = pedido(carro, StatusPedido.DEVOLVIDO, "2026-12-08T09:00", "2026-12-09T09:00",
                "2026-12-10T08:00");
        pedido(carro, StatusPedido.DEVOLVIDO, "2026-12-01T09:00", "2026-12-03T09:00", "2026-12-03T09:00");
        pedido(carro, StatusPedido.CANCELADO, "2026-12-12T09:00", "2026-12-13T09:00", null);
        pedido(carro, StatusPedido.REPROVADO, "2026-12-14T09:00", "2026-12-15T09:00", null);

        mvc.perform(agenda(tokenDono, "2026-12-08", 14))
            .andExpect(jsonPath("$.carros[0].faixas.length()").value(1))
            .andExpect(jsonPath("$.carros[0].faixas[0].pedidoId").value(devolvido.getId()))
            .andExpect(jsonPath("$.carros[0].faixas[0].status").value("DEVOLVIDO"))
            .andExpect(jsonPath("$.carros[0].faixas[0].fim").value("2026-12-10"));
    }

    @Test
    void bloqueioAparece() throws Exception {
        Automovel carro = carro(locadora, true);
        bloqueios.save(new BloqueioAutomovel(carro, LocalDateTime.parse("2026-12-12T00:00"),
                LocalDateTime.parse("2026-12-15T00:00"), "Revisão", AGORA, dono));
        pedido(carro, StatusPedido.APROVADO, "2026-12-09T09:00", "2026-12-11T09:00", null);

        mvc.perform(agenda(tokenAtendente, "2026-12-08", 14))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.carros[0].faixas.length()").value(2))
            .andExpect(jsonPath("$.carros[0].faixas[0].tipo").value("PEDIDO"))
            .andExpect(jsonPath("$.carros[0].faixas[1].tipo").value("BLOQUEIO"))
            .andExpect(jsonPath("$.carros[0].faixas[1].motivo").value("Revisão"))
            .andExpect(jsonPath("$.carros[0].faixas[1].inicio").value("2026-12-12"))
            .andExpect(jsonPath("$.carros[0].faixas[1].fim").value("2026-12-14"))
            .andExpect(jsonPath("$.carros[0].faixas[1].pedidoId").doesNotExist());
    }

    @Test
    void carroDesativadoNaoAparece() throws Exception {
        Automovel ativo = carro(locadora, true);
        Automovel desativado = carro(locadora, false);
        pedido(desativado, StatusPedido.APROVADO, "2026-12-09T09:00", "2026-12-11T09:00", null);

        mvc.perform(agenda(tokenDono, "2026-12-08", 14))
            .andExpect(jsonPath("$.carros.length()").value(1))
            .andExpect(jsonPath("$.carros[0].automovelId").value(ativo.getId()));
    }

    @Test
    void diasForaDe7A31Da400() throws Exception {
        mvc.perform(agenda(tokenDono, "2026-12-08", 40)).andExpect(status().isBadRequest());
        mvc.perform(agenda(tokenDono, "2026-12-08", 6)).andExpect(status().isBadRequest());
        mvc.perform(agenda(tokenDono, "2026-12-08", 7)).andExpect(status().isOk());
        mvc.perform(agenda(tokenDono, "2026-12-08", 31)).andExpect(status().isOk());
    }

    @Test
    void semInicioUsaHoje() throws Exception {
        mvc.perform(get("/api/locadora/agenda").header("Authorization", "Bearer " + tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.inicio").value("2026-12-10"))
            .andExpect(jsonPath("$.dias").value(14));
    }

    @Test
    void naoMisturaDadosDeOutraLocadora() throws Exception {
        Automovel meu = carro(locadora, true);
        Automovel alheio = carro(outra, true);
        pedido(alheio, StatusPedido.APROVADO, "2026-12-09T09:00", "2026-12-11T09:00", null);
        bloqueios.save(new BloqueioAutomovel(alheio, LocalDateTime.parse("2026-12-12T00:00"),
                LocalDateTime.parse("2026-12-15T00:00"), "Revisão", AGORA, dono));

        mvc.perform(agenda(tokenDono, "2026-12-08", 14))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.carros.length()").value(1))
            .andExpect(jsonPath("$.carros[0].automovelId").value(meu.getId()))
            .andExpect(jsonPath("$.carros[0].faixas.length()").value(0));
    }

    @Test
    void semTokenRecebe401() throws Exception {
        mvc.perform(get("/api/locadora/agenda")).andExpect(status().isUnauthorized());
    }

    @Test
    void numeroDeConsultasNaoCresceComCarrosNemPedidos() throws Exception {
        criarCarrosComFaixas(3);
        mvc.perform(agenda(tokenDono, "2026-12-08", 14)).andExpect(status().isOk()); // aquece o cache da sessão
        long comTres = comandosDe(() -> chamar(agenda(tokenDono, "2026-12-08", 14)));

        criarCarrosComFaixas(9);
        long comDoze = comandosDe(() -> chamar(agenda(tokenDono, "2026-12-08", 14)));

        assertThat(comDoze).isEqualTo(comTres);
        assertThat(comDoze).isLessThanOrEqualTo(3);
    }

    // ---------- apoio ----------

    private MockHttpServletRequestBuilder agenda(String token, String inicio, int dias) {
        return get("/api/locadora/agenda").param("inicio", inicio).param("dias", String.valueOf(dias))
                .header("Authorization", "Bearer " + token);
    }

    private long comandosDe(Runnable chamada) {
        Statistics estatisticas = fabrica.unwrap(SessionFactory.class).getStatistics();
        estatisticas.clear();
        chamada.run();
        return estatisticas.getPrepareStatementCount();
    }

    private void chamar(MockHttpServletRequestBuilder requisicao) {
        try {
            mvc.perform(requisicao).andExpect(status().isOk()).andExpect(jsonPath("$.carros").exists());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void criarCarrosComFaixas(int quantos) {
        for (int i = 0; i < quantos; i++) {
            Automovel carro = carro(locadora, true);
            pedido(carro, StatusPedido.RETIRADO, "2026-12-03T09:00", "2026-12-06T09:00", null);
            pedido(carro, StatusPedido.APROVADO, "2026-12-12T09:00", "2026-12-14T09:00", null);
            bloqueios.save(new BloqueioAutomovel(carro, LocalDateTime.parse("2026-12-16T00:00"),
                    LocalDateTime.parse("2026-12-18T00:00"), "Revisão", AGORA, dono));
        }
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

    private Funcionario funcionario(Locadora l, String email, PapelFuncionario papel) {
        Funcionario f = new Funcionario();
        f.setNome(papel.name());
        f.setEmail(email);
        f.setPapel(papel);
        f.setSenha(encoder.encode("segredo123"));
        f.setLocadora(l);
        return funcionarios.save(f);
    }

    private Automovel carro(Locadora l, boolean ativo) {
        int frota = proximaFrota++;
        Automovel a = new Automovel();
        a.setLocadora(l);
        a.setMarca("GM - Chevrolet");
        a.setModelo("ONIX HATCH 1.0");
        a.setAno(2024);
        a.setCor("Branco");
        a.setPlaca((l == locadora ? "AGE" : "OUT") + String.format("%04d", frota));
        a.setNumeroFrota(frota);
        a.setCategoria(Categoria.values()[frota % Categoria.values().length]);
        a.setCambio(Cambio.MANUAL);
        a.setLugares(5);
        a.setMalas(2);
        a.setValorDiaria(new BigDecimal("100.00"));
        a.setAtivo(ativo);
        a.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH));
        a.setItensIncluidos(new ArrayList<>(List.of("Seguro")));
        return automoveis.save(a);
    }

    private PedidoAluguel pedido(Automovel carro, StatusPedido status, String retirada, String devolucao,
            String devolucaoReal) {
        Cliente c = new Cliente();
        c.setNome("Cliente " + (pedidos.count() + 1));
        c.setCpf(String.format("%011d", 92000000000L + pedidos.count() + proximaFrota * 1000L));
        c.setCelular("31988887777");
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(carro.getLocadora());
        c = clientes.save(c);

        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(carro.getLocadora());
        p.setCliente(c);
        p.setAutomovel(carro);
        p.setRetirada(LocalDateTime.parse(retirada));
        p.setDevolucao(LocalDateTime.parse(devolucao));
        if (devolucaoReal != null) p.setDevolucaoReal(LocalDateTime.parse(devolucaoReal));
        p.setStatus(status);
        p.setCriadoEm(LocalDateTime.parse("2026-11-01T10:00"));
        p.setValorDiaria(carro.getValorDiaria());
        p.setQuantidadeDiarias(1);
        p.setValorTotal(new BigDecimal("100.00"));
        return pedidos.save(p);
    }
}

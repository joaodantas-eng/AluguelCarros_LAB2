package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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
import br.pucminas.aluguelcarros.regras.Extras;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.TokenService;
import jakarta.persistence.EntityManagerFactory;

/**
 * Relatório do mês (só do dono). Sem @Transactional de propósito: o teste de consultas
 * precisa ver os comandos SQL de verdade, sem o cache da sessão do teste.
 */
@SpringBootTest(properties = {"spring.jpa.properties.hibernate.generate_statistics=true",
        "aluguelcarros.seguranca.cache-locadora-ativa-segundos=3600"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RelatorioIT {

    @Autowired MockMvc mvc;
    @Autowired EntityManagerFactory fabrica;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;

    Locadora locadora;
    Locadora outra;
    String tokenDono;
    String tokenAtendente;
    int proximaFrota;

    @BeforeEach
    void criarDados() {
        locadora = locadora("Relatório Teste", "relatorio-teste", "66666666000166");
        outra = locadora("Relatório Outra", "relatorio-outra", "66666666000267");
        tokenDono = tokens.gerar(funcionario(locadora, "dono@relatorio-teste.com", PapelFuncionario.DONO));
        tokenAtendente = tokens.gerar(funcionario(locadora, "atendente@relatorio-teste.com", PapelFuncionario.ATENDENTE));
        proximaFrota = 1;
    }

    @AfterEach
    void apagarDados() {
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
    void faturamentoSomaTotalMaisExtrasDosDevolvidosNoMes() throws Exception {
        Automovel carro = carro(locadora, true);
        // Devolvido no mês: 400,00 + 96,00 de extras
        pedido(carro, StatusPedido.DEVOLVIDO, "2026-11-10T09:00", "2026-11-12T09:00", "2026-11-12T10:00", "400.00", "96.00");
        pedido(carro, StatusPedido.DEVOLVIDO, "2026-11-20T09:00", "2026-11-21T09:00", "2026-11-21T09:00", "150.00", "0.00");
        // Devolvido em outro mês, retirado e cancelado não entram no faturamento
        pedido(carro, StatusPedido.DEVOLVIDO, "2026-10-28T09:00", "2026-10-30T09:00", "2026-10-30T09:00", "999.00", "0.00");
        pedido(carro, StatusPedido.RETIRADO, "2026-11-25T09:00", "2026-11-27T09:00", null, "700.00", "0.00");
        pedido(carro, StatusPedido.CANCELADO, "2026-11-05T09:00", "2026-11-06T09:00", null, "300.00", "0.00");

        mvc.perform(relatorio(tokenDono, 2026, 11))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.faturamento").value(646.00))
            .andExpect(jsonPath("$.alugueis").value(2));
    }

    @Test
    void mesSemDevolucaoZeraOFaturamento() throws Exception {
        carro(locadora, true);
        mvc.perform(relatorio(tokenDono, 2026, 11))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.faturamento").value(0.00))
            .andExpect(jsonPath("$.alugueis").value(0));
    }

    @Test
    void pedidoQueCruzaOMesContaSoOsDiasDoMes() throws Exception {
        Automovel carro = carro(locadora, true);
        // Dias 28, 29 e 30 de novembro (30 dias): retirada em 28/11 10h, devolução prevista em 02/12 09h
        pedido(carro, StatusPedido.APROVADO, "2026-11-28T10:00", "2026-12-02T09:00", null, "400.00", "0.00");

        mvc.perform(relatorio(tokenDono, 2026, 11))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ocupacao[0].diasAlugados").value(3))
            .andExpect(jsonPath("$.ocupacao[0].percentual").value(10.0));
        // Em dezembro: dias 1 e 2 de 31
        mvc.perform(relatorio(tokenDono, 2026, 12))
            .andExpect(jsonPath("$.ocupacao[0].diasAlugados").value(2))
            .andExpect(jsonPath("$.ocupacao[0].percentual").value(6.5));
    }

    @Test
    void devolvidoUsaADevolucaoRealEDevolucaoNaMeiaNoiteNaoContaODia() throws Exception {
        Automovel atrasado = carro(locadora, true);
        // Previsto até 12/11, devolvido só em 14/11 às 08h: dias 10 a 14 = 5
        pedido(atrasado, StatusPedido.DEVOLVIDO, "2026-11-10T09:00", "2026-11-12T09:00", "2026-11-14T08:00", "200.00", "0.00");
        Automovel meiaNoite = carro(locadora, true);
        // Devolução à 00:00 do dia 15: dias 10 a 14 = 5
        pedido(meiaNoite, StatusPedido.RETIRADO, "2026-11-10T09:00", "2026-11-15T00:00", null, "200.00", "0.00");

        mvc.perform(relatorio(tokenDono, 2026, 11))
            .andExpect(jsonPath("$.ocupacao[0].diasAlugados").value(5))
            .andExpect(jsonPath("$.ocupacao[1].diasAlugados").value(5));
    }

    @Test
    void doisAlugueisNoMesmoDiaContamEsseDiaUmaVez() throws Exception {
        Automovel carro = carro(locadora, true);
        pedido(carro, StatusPedido.DEVOLVIDO, "2026-11-01T09:00", "2026-11-03T09:00", "2026-11-03T09:00", "100.00", "0.00");
        pedido(carro, StatusPedido.APROVADO, "2026-11-03T14:00", "2026-11-05T09:00", null, "100.00", "0.00");

        mvc.perform(relatorio(tokenDono, 2026, 11))
            .andExpect(jsonPath("$.ocupacao[0].diasAlugados").value(5));
    }

    @Test
    void ocupacaoTrazCarroSemAluguelComZeroSoOsAtivosEOrdenaDoMaiorParaOMenor() throws Exception {
        Automovel pouco = carro(locadora, true);
        Automovel muito = carro(locadora, true);
        Automovel vazio = carro(locadora, true);
        Automovel inativo = carro(locadora, false);
        pedido(pouco, StatusPedido.APROVADO, "2026-11-01T09:00", "2026-11-02T09:00", null, "100.00", "0.00");
        pedido(muito, StatusPedido.APROVADO, "2026-11-01T09:00", "2026-11-11T09:00", null, "100.00", "0.00");
        pedido(inativo, StatusPedido.APROVADO, "2026-11-01T09:00", "2026-11-20T09:00", null, "100.00", "0.00");
        // Pedidos que não ocupam o carro
        pedido(vazio, StatusPedido.EM_ANALISE, "2026-11-01T09:00", "2026-11-20T09:00", null, "100.00", "0.00");
        pedido(vazio, StatusPedido.REPROVADO, "2026-11-01T09:00", "2026-11-20T09:00", null, "100.00", "0.00");

        mvc.perform(relatorio(tokenDono, 2026, 11))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ocupacao.length()").value(3))
            .andExpect(jsonPath("$.ocupacao[0].automovelId").value(muito.getId()))
            .andExpect(jsonPath("$.ocupacao[0].diasAlugados").value(11))
            .andExpect(jsonPath("$.ocupacao[0].numeroFrota").value(muito.getNumeroFrota()))
            .andExpect(jsonPath("$.ocupacao[0].carro").value("Chevrolet Onix"))
            .andExpect(jsonPath("$.ocupacao[1].automovelId").value(pouco.getId()))
            .andExpect(jsonPath("$.ocupacao[1].diasAlugados").value(2))
            .andExpect(jsonPath("$.ocupacao[2].automovelId").value(vazio.getId()))
            .andExpect(jsonPath("$.ocupacao[2].diasAlugados").value(0))
            .andExpect(jsonPath("$.ocupacao[2].percentual").value(0.0));
    }

    @Test
    void naoMisturaDadosDeOutraLocadora() throws Exception {
        Automovel meu = carro(locadora, true);
        Automovel alheio = carro(outra, true);
        pedido(meu, StatusPedido.DEVOLVIDO, "2026-11-10T09:00", "2026-11-12T09:00", "2026-11-12T09:00", "100.00", "10.00");
        pedido(alheio, StatusPedido.DEVOLVIDO, "2026-11-10T09:00", "2026-11-20T09:00", "2026-11-20T09:00", "5000.00", "500.00");

        mvc.perform(relatorio(tokenDono, 2026, 11))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.faturamento").value(110.00))
            .andExpect(jsonPath("$.alugueis").value(1))
            .andExpect(jsonPath("$.ocupacao.length()").value(1))
            .andExpect(jsonPath("$.ocupacao[0].automovelId").value(meu.getId()));
    }

    @Test
    void atendenteRecebe403() throws Exception {
        mvc.perform(relatorio(tokenAtendente, 2026, 11)).andExpect(status().isForbidden());
    }

    @Test
    void semTokenRecebe401() throws Exception {
        mvc.perform(get("/api/locadora/relatorio").param("ano", "2026").param("mes", "11"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void mesOuAnoInvalidoDa400() throws Exception {
        mvc.perform(relatorio(tokenDono, 2026, 13)).andExpect(status().isBadRequest());
        mvc.perform(relatorio(tokenDono, 2026, 0)).andExpect(status().isBadRequest());
        mvc.perform(relatorio(tokenDono, 1500, 5)).andExpect(status().isBadRequest());
    }

    @Test
    void numeroDeConsultasNaoCresceComCarrosNemPedidos() throws Exception {
        criarCarrosComPedidos(3);
        mvc.perform(relatorio(tokenDono, 2026, 11)).andExpect(status().isOk()); // aquece o cache da sessão
        long comTres = comandosDe(() -> chamar(relatorio(tokenDono, 2026, 11)));

        criarCarrosComPedidos(9);
        long comDoze = comandosDe(() -> chamar(relatorio(tokenDono, 2026, 11)));

        assertThat(comDoze).isEqualTo(comTres);
        assertThat(comDoze).isLessThanOrEqualTo(3);
    }

    // ---------- apoio ----------

    private MockHttpServletRequestBuilder relatorio(String token, int ano, int mes) {
        return get("/api/locadora/relatorio").param("ano", String.valueOf(ano)).param("mes", String.valueOf(mes))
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
            mvc.perform(requisicao).andExpect(status().isOk()).andExpect(jsonPath("$.ocupacao").exists());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void criarCarrosComPedidos(int quantos) {
        for (int i = 0; i < quantos; i++) {
            Automovel carro = carro(locadora, true);
            pedido(carro, StatusPedido.DEVOLVIDO, "2026-11-10T09:00", "2026-11-12T09:00", "2026-11-12T09:00", "100.00", "5.00");
            pedido(carro, StatusPedido.APROVADO, "2026-11-20T09:00", "2026-11-22T09:00", null, "100.00", "0.00");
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
        a.setPlaca((l == locadora ? "REL" : "OUT") + String.format("%04d", frota));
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

    private void pedido(Automovel carro, StatusPedido status, String retirada, String devolucao, String devolucaoReal,
            String total, String extras) {
        Cliente c = new Cliente();
        c.setNome("Cliente " + proximaFrota);
        c.setCpf(String.format("%011d", 91000000000L + pedidos.count() + proximaFrota * 1000L));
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
        p.setCriadoEm(LocalDateTime.parse("2026-10-01T10:00"));
        p.setValorDiaria(carro.getValorDiaria());
        p.setQuantidadeDiarias(1);
        p.setValorTotal(new BigDecimal(total));
        p.aplicarExtras(new Extras(null, null, null, null, new BigDecimal(extras)));
        pedidos.save(p);
    }
}

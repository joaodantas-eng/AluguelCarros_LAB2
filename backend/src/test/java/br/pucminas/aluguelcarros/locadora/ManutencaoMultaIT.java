package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import org.springframework.jdbc.core.JdbcTemplate;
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
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LembreteManutencaoRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.MultaRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.RelogioConfig;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTeste;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTesteConfig;
import br.pucminas.aluguelcarros.seguranca.TokenService;
import jakarta.persistence.EntityManagerFactory;

/** Lembretes de manutenção e multas do carro: vencimento, pedido da multa, resumo do dia, isolamento e exclusão. */
// Estatísticas ligadas para o teste de consultas da Frota (mesmas propriedades do AgendaIT: o contexto é reaproveitado)
@SpringBootTest(properties = {"spring.jpa.properties.hibernate.generate_statistics=true",
        "aluguelcarros.seguranca.cache-locadora-ativa-segundos=3600"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class ManutencaoMultaIT {

    private static final LocalDateTime AGORA = LocalDateTime.parse("2026-12-10T10:00");

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired LembreteManutencaoRepository lembretes;
    @Autowired MultaRepository multas;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;
    @Autowired EntityManagerFactory fabrica;

    Locadora locadoraA;
    Locadora locadoraB;
    Automovel onix;
    Automovel hb20;
    Automovel carroDeB;
    Cliente ana;
    String tokenAna;
    String tokenDono;
    String tokenAtendente;
    String tokenDonoB;

    @BeforeEach
    void criarDados() {
        relogio.deslocar(Duration.between(Instant.now(), AGORA.atZone(RelogioConfig.FUSO).toInstant()));
        locadoraA = locadoras.save(locadora("Manutencao A", "manutencao-a", "81818181000181"));
        locadoraB = locadoras.save(locadora("Manutencao B", "manutencao-b", "82828282000182"));
        onix = automoveis.save(carro(locadoraA, "MAN1A11", 1));
        hb20 = automoveis.save(carro(locadoraA, "MAN2B22", 2));
        carroDeB = automoveis.save(carro(locadoraB, "MAN3C33", 1));
        ana = clientes.save(cliente(locadoraA));
        tokenAna = tokens.gerar(ana);
        tokenDono = tokens.gerar(funcionario(locadoraA, "dono@manutencao-a.com", PapelFuncionario.DONO));
        tokenAtendente = tokens.gerar(funcionario(locadoraA, "atendente@manutencao-a.com", PapelFuncionario.ATENDENTE));
        tokenDonoB = tokens.gerar(funcionario(locadoraB, "dono@manutencao-b.com", PapelFuncionario.DONO));
    }

    @AfterEach
    void apagarDados() {
        relogio.voltarAoNormal();
        List<Long> minhas = List.of(locadoraA.getId(), locadoraB.getId());
        List<Long> carros = automoveis.findAll().stream()
                .filter(a -> minhas.contains(a.getLocadora().getId())).map(Automovel::getId).toList();
        multas.deleteAll(multas.findAll().stream().filter(m -> carros.contains(m.getAutomovel().getId())).toList());
        lembretes.deleteAll(lembretes.findAll().stream().filter(l -> carros.contains(l.getAutomovel().getId())).toList());
        pedidos.deleteAll(pedidos.findAll().stream().filter(p -> minhas.contains(p.getLocadora().getId())).toList());
        clientes.deleteAll(clientes.findAll().stream().filter(c -> minhas.contains(c.getLocadora().getId())).toList());
        funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> minhas.contains(f.getLocadora().getId())).toList());
        automoveis.deleteAll(automoveis.findAll().stream().filter(a -> minhas.contains(a.getLocadora().getId())).toList());
        locadoras.deleteAllById(minhas);
    }

    // ---------- lembretes de manutenção ----------

    @Test
    void lembreteVencePorDataAte15DiasAntes() throws Exception {
        criarLembrete(onix, "{\"tipo\":\"LICENCIAMENTO\",\"dataLimite\":\"2026-12-25\"}");
        criarLembrete(onix, "{\"tipo\":\"SEGURO\",\"dataLimite\":\"2026-12-26\"}");
        criarLembrete(onix, "{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-02\"}");

        mvc.perform(comToken(get(rotaManutencao(onix)), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kmAtual").doesNotExist())
            .andExpect(jsonPath("$.lembretes.length()").value(3))
            .andExpect(jsonPath("$.lembretes[?(@.tipo == 'LICENCIAMENTO')].vencendo").value(true))
            .andExpect(jsonPath("$.lembretes[?(@.tipo == 'SEGURO')].vencendo").value(false))
            .andExpect(jsonPath("$.lembretes[?(@.tipo == 'REVISAO')].vencendo").value(true));
    }

    @Test
    void lembreteVencePorKmAte500KmAntes() throws Exception {
        // Km atual = maior km de retirada ou de devolução entre os pedidos do carro
        PedidoAluguel p1 = pedido(onix, StatusPedido.DEVOLVIDO, "2026-11-01T09:00", "2026-11-03T09:00");
        p1.setKmRetirada(40000);
        p1.setKmDevolucao(41200);
        pedidos.save(p1);
        PedidoAluguel p2 = pedido(onix, StatusPedido.RETIRADO, "2026-12-08T09:00", "2026-12-12T09:00");
        p2.setKmRetirada(41500);
        pedidos.save(p2);

        criarLembrete(onix, "{\"tipo\":\"TROCA_OLEO\",\"kmLimite\":42000}");
        criarLembrete(onix, "{\"tipo\":\"REVISAO\",\"kmLimite\":42001}");
        criarLembrete(onix, "{\"tipo\":\"OUTRO\",\"descricao\":\"Pneus\",\"kmLimite\":41000}");

        mvc.perform(comToken(get(rotaManutencao(onix)), tokenDono))
            .andExpect(jsonPath("$.kmAtual").value(41500))
            .andExpect(jsonPath("$.lembretes[?(@.tipo == 'TROCA_OLEO')].vencendo").value(true))
            .andExpect(jsonPath("$.lembretes[?(@.tipo == 'REVISAO')].vencendo").value(false))
            .andExpect(jsonPath("$.lembretes[?(@.tipo == 'OUTRO')].vencendo").value(true))
            .andExpect(jsonPath("$.lembretes[?(@.tipo == 'OUTRO')].descricao").value("Pneus"));
    }

    @Test
    void lembreteSemDataESemKmDa400() throws Exception {
        mvc.perform(comToken(post(rotaManutencao(onix)), tokenDono).content("{\"tipo\":\"REVISAO\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe a data limite ou o km limite"));
        mvc.perform(comToken(post(rotaManutencao(onix)), tokenDono)
                .content("{\"tipo\":\"XYZ\",\"dataLimite\":\"2026-12-25\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(comToken(post(rotaManutencao(onix)), tokenDono)
                .content("{\"tipo\":\"OUTRO\",\"descricao\":\"" + "x".repeat(81) + "\",\"dataLimite\":\"2026-12-25\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A descrição pode ter até 80 caracteres"));
        assertThat(lembretes.findAll().stream().filter(l -> l.getAutomovel().getId().equals(onix.getId()))).isEmpty();
    }

    @Test
    void concluirMarcaComADataEParaDeVencer() throws Exception {
        Long id = criarLembrete(onix, "{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-12\"}");

        mvc.perform(comToken(patch(rotaManutencao(onix) + "/" + id + "/concluir"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.concluidoEm", startsWith("2026-12-10T10:00")))
            .andExpect(jsonPath("$.vencendo").value(false));

        mvc.perform(comToken(get("/api/locadora/pedidos/resumo-do-dia"), tokenDono))
            .andExpect(jsonPath("$.manutencoesVencendo").value(0));
    }

    @Test
    void apagarLembrete() throws Exception {
        Long id = criarLembrete(onix, "{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-12\"}");

        mvc.perform(comToken(delete(rotaManutencao(onix) + "/" + id), tokenDono)).andExpect(status().isNoContent());
        assertThat(lembretes.findById(id)).isEmpty();
    }

    // ---------- multas ----------

    @Test
    void multaNoInstanteDaRetiradaCaiNoPedido() throws Exception {
        PedidoAluguel p = pedido(onix, StatusPedido.DEVOLVIDO, "2026-12-01T09:00", "2026-12-03T09:00");
        p.setDevolucaoReal(LocalDateTime.parse("2026-12-03T08:30"));
        pedidos.save(p);

        mvc.perform(comToken(post(rotaMultas(onix)), tokenAtendente)
                .content(multa("2026-12-01T09:00", "  Excesso de velocidade  ", "195.234")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.pedidoId").value(p.getId()))
            .andExpect(jsonPath("$.clienteNome").value("Ana Souza"))
            .andExpect(jsonPath("$.clienteCelular").value("31988887777"))
            .andExpect(jsonPath("$.descricao").value("Excesso de velocidade"))
            .andExpect(jsonPath("$.valor").value(195.23))
            .andExpect(jsonPath("$.situacao").value("PENDENTE"));
        // E no instante exato da devolução real também
        mvc.perform(comToken(post(rotaMultas(onix)), tokenAtendente)
                .content(multa("2026-12-03T08:30", "Estacionamento", "88.38")))
            .andExpect(jsonPath("$.pedidoId").value(p.getId()));
    }

    @Test
    void multaEntreAlugueisFicaSemPedido() throws Exception {
        PedidoAluguel antes = pedido(onix, StatusPedido.DEVOLVIDO, "2026-12-01T09:00", "2026-12-03T09:00");
        antes.setDevolucaoReal(LocalDateTime.parse("2026-12-03T08:30"));
        pedidos.save(antes);
        PedidoAluguel depois = pedido(onix, StatusPedido.DEVOLVIDO, "2026-12-05T09:00", "2026-12-06T09:00");
        depois.setDevolucaoReal(LocalDateTime.parse("2026-12-06T09:00"));
        pedidos.save(depois);
        // Pedido aprovado (o carro não saiu) e pedido de outro carro não contam
        pedido(onix, StatusPedido.APROVADO, "2026-12-03T10:00", "2026-12-05T08:00");
        PedidoAluguel outroCarro = pedido(hb20, StatusPedido.DEVOLVIDO, "2026-12-03T09:00", "2026-12-05T09:00");
        outroCarro.setDevolucaoReal(LocalDateTime.parse("2026-12-05T09:00"));
        pedidos.save(outroCarro);

        mvc.perform(comToken(post(rotaMultas(onix)), tokenDono)
                .content(multa("2026-12-04T15:00", "Avanço de sinal", "293.47")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.pedidoId").doesNotExist())
            .andExpect(jsonPath("$.clienteNome").doesNotExist());
    }

    @Test
    void multaComOCarroRetiradoCaiNoPedido() throws Exception {
        // Devolução prevista já passou, mas o carro continua com o cliente: conta até agora
        PedidoAluguel p = pedido(onix, StatusPedido.RETIRADO, "2026-12-05T09:00", "2026-12-08T09:00");

        mvc.perform(comToken(post(rotaMultas(onix)), tokenDono)
                .content(multa("2026-12-09T22:00", "Excesso de velocidade", "130.16")))
            .andExpect(jsonPath("$.pedidoId").value(p.getId()));
    }

    @Test
    void multaNoFuturoOuSemDescricaoOuValorDa400() throws Exception {
        mvc.perform(comToken(post(rotaMultas(onix)), tokenDono).content(multa("2026-12-10T10:01", "Radar", "100")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A data da infração não pode ser no futuro"));
        mvc.perform(comToken(post(rotaMultas(onix)), tokenDono).content(multa("2026-12-09T10:00", "  ", "100")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A descrição precisa ter de 1 a 120 caracteres"));
        mvc.perform(comToken(post(rotaMultas(onix)), tokenDono)
                .content(multa("2026-12-09T10:00", "x".repeat(121), "100")))
            .andExpect(status().isBadRequest());
        mvc.perform(comToken(post(rotaMultas(onix)), tokenDono).content(multa("2026-12-09T10:00", "Radar", "0")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O valor precisa ser maior que zero"));
    }

    @Test
    void multaAcimaDoLimiteDa400ComOMaximo() throws Exception {
        mvc.perform(comToken(post(rotaMultas(onix)), tokenDono)
                .content(multa("2026-12-09T10:00", "Radar", "100000000")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O valor da multa pode ser no máximo R$ 99.999.999,99."));
    }

    @Test
    void trocarASituacaoDaMulta() throws Exception {
        Long id = criarMulta(onix, "2026-12-09T10:00");

        mvc.perform(comToken(patch(rotaMultas(onix) + "/" + id), tokenAtendente)
                .content("{\"situacao\":\"COBRADA_DO_CLIENTE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacao").value("COBRADA_DO_CLIENTE"));
        mvc.perform(comToken(patch(rotaMultas(onix) + "/" + id), tokenAtendente).content("{\"situacao\":\"XYZ\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(comToken(get(rotaMultas(onix)), tokenDono))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].situacao").value("COBRADA_DO_CLIENTE"));
    }

    // ---------- resumo do dia ----------

    @Test
    void resumoDoDiaContaLembretesVencendoEMultasPendentes() throws Exception {
        PedidoAluguel p = pedido(hb20, StatusPedido.DEVOLVIDO, "2026-11-01T09:00", "2026-11-03T09:00");
        p.setKmRetirada(10000);
        p.setKmDevolucao(10300);
        pedidos.save(p);
        criarLembrete(onix, "{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-20\"}");        // vencendo
        criarLembrete(onix, "{\"tipo\":\"SEGURO\",\"dataLimite\":\"2027-03-01\"}");         // não
        criarLembrete(onix, "{\"tipo\":\"TROCA_OLEO\",\"kmLimite\":1000}");                // km desconhecido
        criarLembrete(hb20, "{\"tipo\":\"TROCA_OLEO\",\"kmLimite\":10800}");               // vencendo por km
        criarLembrete(hb20, "{\"tipo\":\"REVISAO\",\"kmLimite\":10801}");                  // não
        Long concluido = criarLembrete(hb20, "{\"tipo\":\"OUTRO\",\"dataLimite\":\"2026-12-01\"}");
        mvc.perform(comToken(patch(rotaManutencao(hb20) + "/" + concluido + "/concluir"), tokenDono));
        criarMulta(onix, "2026-12-09T10:00");
        Long cobrada = criarMulta(onix, "2026-12-09T11:00");
        mvc.perform(comToken(patch(rotaMultas(onix) + "/" + cobrada), tokenDono)
                .content("{\"situacao\":\"PAGA_PELA_LOCADORA\"}"));
        // Os de outra locadora não entram
        criarLembreteB("{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-11\"}");
        mvc.perform(comToken(post(rotaMultas(carroDeB)), tokenDonoB).content(multa("2026-12-09T10:00", "Radar", "100")));

        mvc.perform(comToken(get("/api/locadora/pedidos/resumo-do-dia"), tokenAtendente))
            .andExpect(jsonPath("$.manutencoesVencendo").value(2))
            .andExpect(jsonPath("$.multasPendentes").value(1));
        mvc.perform(comToken(get("/api/locadora/pedidos/resumo-do-dia"), tokenDonoB))
            .andExpect(jsonPath("$.manutencoesVencendo").value(1))
            .andExpect(jsonPath("$.multasPendentes").value(1));
    }

    // ---------- frota com etiquetas ----------

    @Test
    void listaDaFrotaContaLembretesVencendoEMultasPendentesDeCadaCarro() throws Exception {
        PedidoAluguel p = pedido(hb20, StatusPedido.DEVOLVIDO, "2026-11-01T09:00", "2026-11-03T09:00");
        p.setKmRetirada(10000);
        p.setKmDevolucao(10300);
        pedidos.save(p);
        criarLembrete(onix, "{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-20\"}");        // vencendo
        criarLembrete(onix, "{\"tipo\":\"LICENCIAMENTO\",\"dataLimite\":\"2026-12-01\"}");  // vencido
        criarLembrete(onix, "{\"tipo\":\"SEGURO\",\"dataLimite\":\"2027-03-01\"}");         // não
        criarLembrete(hb20, "{\"tipo\":\"TROCA_OLEO\",\"kmLimite\":10800}");               // vencendo por km
        Long concluido = criarLembrete(hb20, "{\"tipo\":\"OUTRO\",\"dataLimite\":\"2026-12-01\"}");
        mvc.perform(comToken(patch(rotaManutencao(hb20) + "/" + concluido + "/concluir"), tokenDono));
        criarMulta(hb20, "2026-12-09T10:00");
        criarMulta(hb20, "2026-12-09T11:00");
        Long paga = criarMulta(onix, "2026-12-09T12:00");
        mvc.perform(comToken(patch(rotaMultas(onix) + "/" + paga), tokenDono)
                .content("{\"situacao\":\"PAGA_PELA_LOCADORA\"}"));
        // Outra locadora não conta
        criarLembreteB("{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-11\"}");

        mvc.perform(comToken(get("/api/locadora/automoveis"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(onix.getId()))
            .andExpect(jsonPath("$.content[0].lembretesVencendo").value(2))
            .andExpect(jsonPath("$.content[0].multasPendentes").value(0))
            .andExpect(jsonPath("$.content[1].id").value(hb20.getId()))
            .andExpect(jsonPath("$.content[1].lembretesVencendo").value(1))
            .andExpect(jsonPath("$.content[1].multasPendentes").value(2));
        mvc.perform(comToken(get("/api/locadora/automoveis/" + hb20.getId()), tokenDono))
            .andExpect(jsonPath("$.lembretesVencendo").value(1))
            .andExpect(jsonPath("$.multasPendentes").value(2));
    }

    @Test
    void listaDaFrotaNaoFazUmaConsultaPorCarro() throws Exception {
        criarLembrete(onix, "{\"tipo\":\"REVISAO\",\"kmLimite\":5000}");
        criarMulta(onix, "2026-12-09T10:00");
        long comDois = comandosDe(get("/api/locadora/automoveis"));

        for (int i = 3; i <= 8; i++) {
            Automovel extra = automoveis.save(carro(locadoraA, "MXA" + i + "A1" + i, i));
            criarLembrete(extra, "{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-12\"}");
            criarLembrete(extra, "{\"tipo\":\"TROCA_OLEO\",\"kmLimite\":5000}");
            criarMulta(extra, "2026-12-09T10:00");
        }
        long comOito = comandosDe(get("/api/locadora/automoveis"));

        assertThat(comOito).isEqualTo(comDois);
    }

    // ---------- isolamento ----------

    @Test
    void outraLocadoraNaoVeNemMexe() throws Exception {
        Long lembrete = criarLembrete(onix, "{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-12\"}");
        Long multa = criarMulta(onix, "2026-12-09T10:00");

        mvc.perform(comToken(get(rotaManutencao(onix)), tokenDonoB)).andExpect(status().isNotFound());
        mvc.perform(comToken(post(rotaManutencao(onix)), tokenDonoB)
                .content("{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-12\"}"))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(patch(rotaManutencao(onix) + "/" + lembrete + "/concluir"), tokenDonoB))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(patch(rotaManutencao(carroDeB) + "/" + lembrete + "/concluir"), tokenDonoB))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(delete(rotaManutencao(carroDeB) + "/" + lembrete), tokenDonoB))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(get(rotaMultas(onix)), tokenDonoB)).andExpect(status().isNotFound());
        mvc.perform(comToken(post(rotaMultas(onix)), tokenDonoB).content(multa("2026-12-09T10:00", "Radar", "100")))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(patch(rotaMultas(carroDeB) + "/" + multa), tokenDonoB)
                .content("{\"situacao\":\"PAGA_PELA_LOCADORA\"}"))
            .andExpect(status().isNotFound());
        // O lembrete de um carro não aparece em outro carro da mesma locadora
        mvc.perform(comToken(patch(rotaManutencao(hb20) + "/" + lembrete + "/concluir"), tokenDono))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(get(rotaMultas(hb20)), tokenDono)).andExpect(jsonPath("$.length()").value(0));

        assertThat(lembretes.findById(lembrete).orElseThrow().getConcluidoEm()).isNull();
        assertThat(multas.findById(multa).orElseThrow().getSituacao().name()).isEqualTo("PENDENTE");
    }

    @Test
    void clienteNaoAcessa() throws Exception {
        mvc.perform(comToken(get(rotaManutencao(onix)), tokenAna)).andExpect(status().isForbidden());
        mvc.perform(comToken(get(rotaMultas(onix)), tokenAna)).andExpect(status().isForbidden());
    }

    // ---------- exclusões ----------

    @Test
    void exclusaoDeContaDeixaAMultaSemPedido() throws Exception {
        PedidoAluguel p = pedido(onix, StatusPedido.DEVOLVIDO, "2026-12-01T09:00", "2026-12-03T09:00");
        p.setDevolucaoReal(LocalDateTime.parse("2026-12-03T09:00"));
        pedidos.save(p);
        Long id = criarMulta(onix, "2026-12-02T10:00");
        assertThat(pedidoDaMulta(id)).isEqualTo(p.getId());

        mvc.perform(comToken(delete("/api/cliente/perfil"), tokenAna).content("{\"senhaAtual\":\"segredo123\"}")).andExpect(status().isNoContent());

        assertThat(pedidos.findById(p.getId())).isEmpty();
        assertThat(multas.findById(id)).isPresent();
        assertThat(pedidoDaMulta(id)).isNull();
        mvc.perform(comToken(get(rotaMultas(onix)), tokenDono))
            .andExpect(jsonPath("$[0].pedidoId").doesNotExist());
    }

    @Test
    void apagarPedidoEmLoteDeixaAMultaSemPedido() throws Exception {
        // Como a limpeza de contratos faz com os pedidos órfãos (deleteAllByIdInBatch)
        PedidoAluguel p = pedido(onix, StatusPedido.DEVOLVIDO, "2026-12-01T09:00", "2026-12-03T09:00");
        p.setDevolucaoReal(LocalDateTime.parse("2026-12-03T09:00"));
        pedidos.save(p);
        Long id = criarMulta(onix, "2026-12-02T10:00");

        pedidos.deleteAllByIdInBatch(List.of(p.getId()));

        assertThat(pedidoDaMulta(id)).isNull();
    }

    @Test
    void excluirCarroSemPedidosNemMultasLevaOsLembretes() throws Exception {
        Long lembrete = criarLembrete(onix, "{\"tipo\":\"REVISAO\",\"dataLimite\":\"2026-12-12\"}");

        mvc.perform(comToken(delete("/api/locadora/automoveis/" + onix.getId()), tokenDono))
            .andExpect(status().isNoContent());
        assertThat(lembretes.findById(lembrete)).isEmpty();
        assertThat(automoveis.findById(onix.getId())).isEmpty();
    }

    @Test
    void excluirCarroComMultaSoDesativaEGuardaAMulta() throws Exception {
        // Multa de qualquer situação conta como histórico, igual a um pedido
        Long multa = criarMulta(onix, "2026-12-09T10:00");
        mvc.perform(comToken(patch(rotaMultas(onix) + "/" + multa), tokenDono)
                .content("{\"situacao\":\"PAGA_PELA_LOCADORA\"}"))
            .andExpect(status().isOk());

        mvc.perform(comToken(delete("/api/locadora/automoveis/" + onix.getId()), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ativo").value(false));
        assertThat(multas.findById(multa)).isPresent();
        assertThat(automoveis.findById(onix.getId())).get().extracting(Automovel::isAtivo).isEqualTo(false);
    }

    // ---------- apoio ----------

    private long comandosDe(MockHttpServletRequestBuilder requisicao) throws Exception {
        Statistics estatisticas = fabrica.unwrap(SessionFactory.class).getStatistics();
        estatisticas.clear();
        mvc.perform(comToken(requisicao, tokenDono)).andExpect(status().isOk());
        return estatisticas.getPrepareStatementCount();
    }

    private Long pedidoDaMulta(Long multaId) {
        return jdbc.queryForObject("select pedido_id from multas where id = ?", Long.class, multaId);
    }

    private Long criarLembrete(Automovel carro, String corpo) throws Exception {
        String resposta = mvc.perform(comToken(post(rotaManutencao(carro)), tokenDono).content(corpo))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private void criarLembreteB(String corpo) throws Exception {
        mvc.perform(comToken(post(rotaManutencao(carroDeB)), tokenDonoB).content(corpo)).andExpect(status().isCreated());
    }

    private Long criarMulta(Automovel carro, String infracao) throws Exception {
        String resposta = mvc.perform(comToken(post(rotaMultas(carro)), tokenDono)
                .content(multa(infracao, "Excesso de velocidade", "130.16")))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private static String rotaManutencao(Automovel carro) {
        return "/api/locadora/automoveis/" + carro.getId() + "/manutencao";
    }

    private static String rotaMultas(Automovel carro) {
        return "/api/locadora/automoveis/" + carro.getId() + "/multas";
    }

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private static String multa(String infracao, String descricao, String valor) {
        return "{\"dataInfracao\":\"" + infracao + "\",\"descricao\":\"" + descricao + "\",\"valor\":" + valor + "}";
    }

    private PedidoAluguel pedido(Automovel carro, StatusPedido status, String retirada, String devolucao) {
        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(locadoraA);
        p.setCliente(ana);
        p.setAutomovel(carro);
        p.setRetirada(LocalDateTime.parse(retirada));
        p.setDevolucao(LocalDateTime.parse(devolucao));
        p.setCriadoEm(AGORA.minusDays(20));
        p.setStatus(status);
        p.setValorDiaria(carro.getValorDiaria());
        p.setQuantidadeDiarias(1);
        p.setValorTotal(carro.getValorDiaria());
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
        c.setNome("Ana Souza");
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
        return l;
    }

    private static Automovel carro(Locadora locadora, String placa, int frota) {
        Automovel a = new Automovel();
        a.setLocadora(locadora);
        a.setMarca("Chevrolet");
        a.setModelo("Onix");
        a.setAno(2024);
        a.setCor("Branco");
        a.setPlaca(placa);
        a.setNumeroFrota(frota);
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

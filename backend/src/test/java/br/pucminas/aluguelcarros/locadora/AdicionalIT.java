package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import br.pucminas.aluguelcarros.model.Adicional;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.model.PedidoAdicional;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.repository.AdicionalRepository;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Adicionais: a configuração do dono, a vitrine, o retrato no pedido e o recálculo na edição. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdicionalIT {

    // 5 diárias (12 a 17/01/2027) e 7 diárias (12 a 19/01/2027), sempre no futuro
    private static final String RETIRADA = "2027-01-12T09:00";
    private static final String DEVOLUCAO_5 = "2027-01-17T09:00";
    private static final String DEVOLUCAO_7 = "2027-01-19T09:00";

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired AdicionalRepository adicionais;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired TransactionTemplate transacao;

    Locadora locadora;
    Locadora outra;
    Automovel carro;
    String tokenDono;
    String tokenAtendente;
    String tokenDonoOutra;
    String tokenCliente;

    @BeforeEach
    void criarDados() {
        locadora = locadora("Adicionais Teste", "adicionais-teste", "77777777000177");
        outra = locadora("Adicionais Outra", "adicionais-outra", "77777777000258");
        tokenDono = tokens.gerar(funcionario(locadora, "dono@adicionais-teste.com", PapelFuncionario.DONO));
        tokenAtendente = tokens.gerar(funcionario(locadora, "atendente@adicionais-teste.com", PapelFuncionario.ATENDENTE));
        tokenDonoOutra = tokens.gerar(funcionario(outra, "dono@adicionais-outra.com", PapelFuncionario.DONO));
        carro = automoveis.save(carro(locadora));
        tokenCliente = tokens.gerar(cliente(locadora));
    }

    @AfterEach
    void apagarDados() {
        for (Locadora l : List.of(locadora, outra)) {
            Long id = l.getId();
            pedidos.deleteAll(pedidos.findAll().stream().filter(p -> p.getLocadora().getId().equals(id)).toList());
            adicionais.deleteAll(adicionais.findByLocadoraIdOrderByOrdemAscIdAsc(id));
            clientes.deleteAll(clientes.findAll().stream().filter(c -> c.getLocadora().getId().equals(id)).toList());
            funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> f.getLocadora().getId().equals(id)).toList());
            automoveis.deleteAll(automoveis.findAll().stream().filter(a -> a.getLocadora().getId().equals(id)).toList());
            locadoras.deleteById(id);
        }
    }

    // ===================== Configuração (só o dono) =====================

    @Test
    void donoCadastraListaEAltera() throws Exception {
        Long id = criarAdicional(tokenDono, "  Cadeirinha infantil  ", "15", "POR_DIA");

        mvc.perform(comToken(get("/api/locadora/adicionais"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(id))
            .andExpect(jsonPath("$[0].nome").value("Cadeirinha infantil"))
            .andExpect(jsonPath("$[0].valor").value(15.00))
            .andExpect(jsonPath("$[0].cobranca").value("POR_DIA"))
            .andExpect(jsonPath("$[0].ativo").value(true));

        mvc.perform(comToken(put("/api/locadora/adicionais/" + id), tokenDono)
                .content(adicional("Cadeirinha", "20.50", "POR_ALUGUEL", false)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Cadeirinha"))
            .andExpect(jsonPath("$.valor").value(20.50))
            .andExpect(jsonPath("$.cobranca").value("POR_ALUGUEL"))
            .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    void atendenteNaoMexeNosAdicionais() throws Exception {
        mvc.perform(comToken(get("/api/locadora/adicionais"), tokenAtendente)).andExpect(status().isForbidden());
        mvc.perform(comToken(post("/api/locadora/adicionais"), tokenAtendente)
                .content(adicional("Cadeirinha", "15.00", "POR_DIA", true)))
            .andExpect(status().isForbidden());
        Long id = criarAdicional(tokenDono, "Cadeirinha", "15.00", "POR_DIA");
        mvc.perform(comToken(put("/api/locadora/adicionais/" + id), tokenAtendente)
                .content(adicional("Cadeirinha", "1.00", "POR_DIA", true)))
            .andExpect(status().isForbidden());
        mvc.perform(comToken(get("/api/locadora/adicionais"), tokenCliente)).andExpect(status().isForbidden());
    }

    @Test
    void cadaLocadoraVeSoOsSeus() throws Exception {
        Long id = criarAdicional(tokenDono, "Cadeirinha", "15.00", "POR_DIA");
        mvc.perform(comToken(get("/api/locadora/adicionais"), tokenDonoOutra))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(comToken(put("/api/locadora/adicionais/" + id), tokenDonoOutra)
                .content(adicional("Roubado", "1.00", "POR_DIA", true)))
            .andExpect(status().isNotFound());
        assertThat(adicionais.findById(id).orElseThrow().getNome()).isEqualTo("Cadeirinha");
    }

    @Test
    void maisDeDezAdicionaisDa400() throws Exception {
        for (int i = 1; i <= 10; i++) {
            criarAdicional(tokenDono, "Adicional " + i, "10.00", "POR_ALUGUEL");
        }
        mvc.perform(comToken(post("/api/locadora/adicionais"), tokenDono)
                .content(adicional("Adicional 11", "10.00", "POR_ALUGUEL", true)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A locadora pode ter no máximo 10 adicionais. Altere um que não usa mais."));
        // A outra locadora tem a própria conta
        criarAdicional(tokenDonoOutra, "Adicional 1", "10.00", "POR_ALUGUEL");
    }

    @Test
    void validaNomeValorECobranca() throws Exception {
        String[][] invalidos = {
            {"A", "10.00", "\"POR_DIA\"", "O nome do adicional precisa ter de 2 a 40 caracteres"},
            {"x".repeat(41), "10.00", "\"POR_DIA\"", "O nome do adicional precisa ter de 2 a 40 caracteres"},
            {"Cadeirinha", "0.00", "\"POR_DIA\"", "O valor vai de R$ 0,01 a R$ 9.999,99"},
            {"Cadeirinha", "10000.00", "\"POR_DIA\"", "O valor vai de R$ 0,01 a R$ 9.999,99"},
            {"Cadeirinha", "1.001", "\"POR_DIA\"", "O valor vai de R$ 0,01 a R$ 9.999,99"},
            {"Cadeirinha", "10.00", "null", "Escolha se a cobrança é por dia ou por aluguel"},
        };
        for (String[] caso : invalidos) {
            mvc.perform(comToken(post("/api/locadora/adicionais"), tokenDono)
                    .content("{\"nome\":\"" + caso[0] + "\",\"valor\":" + caso[1] + ",\"cobranca\":" + caso[2] + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(caso[3]));
        }
        // Os limites valem
        criarAdicional(tokenDono, "AB", "0.01", "POR_DIA");
        criarAdicional(tokenDono, "y".repeat(40), "9999.99", "POR_ALUGUEL");
        // Nome repetido (sem diferenciar maiúsculas)
        mvc.perform(comToken(post("/api/locadora/adicionais"), tokenDono)
                .content(adicional("ab", "1.00", "POR_DIA", true)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Já existe um adicional com este nome"));
    }

    // ===================== Vitrine =====================

    @Test
    void detalheDoCarroMostraSoOsAtivosDaLocadora() throws Exception {
        Long cadeirinha = criarAdicional(tokenDono, "Cadeirinha infantil", "15.00", "POR_DIA");
        Long inativo = criarAdicional(tokenDono, "GPS", "5.00", "POR_DIA");
        desativar(inativo);
        criarAdicional(tokenDono, "Motorista extra", "50.00", "POR_ALUGUEL");
        criarAdicional(tokenDonoOutra, "Da outra", "1.00", "POR_DIA");

        mvc.perform(get("/api/l/adicionais-teste/automoveis/" + carro.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.adicionais.length()").value(2))
            .andExpect(jsonPath("$.adicionais[0].id").value(cadeirinha))
            .andExpect(jsonPath("$.adicionais[0].nome").value("Cadeirinha infantil"))
            .andExpect(jsonPath("$.adicionais[0].valor").value(15.00))
            .andExpect(jsonPath("$.adicionais[0].cobranca").value("POR_DIA"))
            .andExpect(jsonPath("$.adicionais[0].ativo").doesNotExist())
            .andExpect(jsonPath("$.adicionais[1].nome").value("Motorista extra"));
    }

    // ===================== Pedido =====================

    @Test
    void pedidoGravaORetratoEOTotalComAdicionais() throws Exception {
        Long cadeirinha = criarAdicional(tokenDono, "Cadeirinha infantil", "15.00", "POR_DIA");
        Long motorista = criarAdicional(tokenDono, "Motorista extra", "50.00", "POR_ALUGUEL");

        // 5 diárias × 200 = 1.000; cadeirinha 5 × 15 = 75; motorista 50; total 1.125
        String resposta = mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(motorista, cadeirinha, cadeirinha), null)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.valorAdicionais").value(125.00))
            .andExpect(jsonPath("$.valorTotal").value(1125.00))
            .andExpect(jsonPath("$.adicionais.length()").value(2))
            .andExpect(jsonPath("$.adicionais[0].nome").value("Cadeirinha infantil"))
            .andExpect(jsonPath("$.adicionais[0].valor").value(15.00))
            .andExpect(jsonPath("$.adicionais[0].cobranca").value("POR_DIA"))
            .andExpect(jsonPath("$.adicionais[0].valorTotal").value(75.00))
            .andExpect(jsonPath("$.adicionais[1].nome").value("Motorista extra"))
            .andExpect(jsonPath("$.adicionais[1].valorTotal").value(50.00))
            .andReturn().getResponse().getContentAsString();
        Long id = idDe(resposta);

        List<PedidoAdicional> gravados = transacao.execute(t -> {
            List<PedidoAdicional> lista = pedidos.findById(id).orElseThrow().getAdicionais();
            lista.forEach(PedidoAdicional::getNome);
            return List.copyOf(lista);
        });
        assertThat(gravados).extracting(PedidoAdicional::getNome).containsExactly("Cadeirinha infantil", "Motorista extra");
        assertThat(gravados).extracting(PedidoAdicional::getValorTotal)
            .usingElementComparator(BigDecimal::compareTo)
            .containsExactly(new BigDecimal("75.00"), new BigDecimal("50.00"));

        // A equipe vê o mesmo retrato
        mvc.perform(comToken(get("/api/locadora/pedidos?numero=" + id), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].valorAdicionais").value(125.00))
            .andExpect(jsonPath("$.content[0].valorTotal").value(1125.00))
            .andExpect(jsonPath("$.content[0].adicionais[1].nome").value("Motorista extra"));
    }

    @Test
    void comDescontoODescontoNaoIncideSobreOsAdicionais() throws Exception {
        locadora.setDescontoSemanaPct(10);
        locadoras.save(locadora);
        Long cadeirinha = criarAdicional(tokenDono, "Cadeirinha infantil", "15.00", "POR_DIA");

        // 7 × 200 = 1.400; 10% = 140; cadeirinha 7 × 15 = 105; total 1.400 − 140 + 105 = 1.365
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content(pedido(DEVOLUCAO_7, List.of(cadeirinha), null)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.descontoPct").value(10))
            .andExpect(jsonPath("$.valorDesconto").value(140.00))
            .andExpect(jsonPath("$.valorAdicionais").value(105.00))
            .andExpect(jsonPath("$.valorTotal").value(1365.00));
    }

    @Test
    void semAdicionaisOPedidoFicaComoAntes() throws Exception {
        criarAdicional(tokenDono, "Cadeirinha infantil", "15.00", "POR_DIA");
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content(pedido(DEVOLUCAO_5, null, null)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.valorAdicionais").value(0.00))
            .andExpect(jsonPath("$.valorTotal").value(1000.00))
            .andExpect(jsonPath("$.adicionais.length()").value(0));
    }

    @Test
    void mudarOAdicionalDepoisNaoMudaOPedido() throws Exception {
        Long cadeirinha = criarAdicional(tokenDono, "Cadeirinha infantil", "15.00", "POR_DIA");
        Long id = idDe(mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(cadeirinha), null)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString());

        mvc.perform(comToken(put("/api/locadora/adicionais/" + cadeirinha), tokenDono)
                .content(adicional("Cadeirinha nova", "99.00", "POR_ALUGUEL", false)))
            .andExpect(status().isOk());

        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenCliente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(id))
            .andExpect(jsonPath("$[0].valorTotal").value(1075.00))
            .andExpect(jsonPath("$[0].adicionais[0].nome").value("Cadeirinha infantil"))
            .andExpect(jsonPath("$[0].adicionais[0].valor").value(15.00))
            .andExpect(jsonPath("$[0].adicionais[0].cobranca").value("POR_DIA"))
            .andExpect(jsonPath("$[0].adicionais[0].valorTotal").value(75.00));
    }

    @Test
    void adicionalInativoOuDeOutraLocadoraDa400() throws Exception {
        Long inativo = criarAdicional(tokenDono, "GPS", "5.00", "POR_DIA");
        desativar(inativo);
        Long daOutra = criarAdicional(tokenDonoOutra, "Da outra", "1.00", "POR_DIA");

        for (Long id : List.of(inativo, daOutra, 999999L)) {
            mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                    .content(pedido(DEVOLUCAO_5, List.of(id), null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Adicional indisponível"));
        }
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content("{\"automovelId\":" + carro.getId() + ",\"retirada\":\"" + RETIRADA + "\",\"devolucao\":\""
                        + DEVOLUCAO_5 + "\",\"adicionais\":[null]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Adicional indisponível"));
        assertThat(pedidos.findAll().stream().filter(p -> p.getLocadora().getId().equals(locadora.getId()))).isEmpty();
    }

    @Test
    void maisDeDezAdicionaisNoPedidoDa400() throws Exception {
        List<Long> onze = List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L, 11L);
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content(pedido(DEVOLUCAO_5, onze, null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Escolha no máximo 10 adicionais"));
    }

    // Só a observação mudou (sem mandar a lista, ou com a mesma lista): o preço fica, mesmo com o adicional mudado
    @Test
    void editarSoAObservacaoMantemOPreco() throws Exception {
        Long cadeirinha = criarAdicional(tokenDono, "Cadeirinha infantil", "15.00", "POR_DIA");
        Long id = idDe(mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(cadeirinha), null)))
            .andReturn().getResponse().getContentAsString());
        mvc.perform(comToken(put("/api/locadora/adicionais/" + cadeirinha), tokenDono)
                .content(adicional("Cadeirinha infantil", "30.00", "POR_DIA", true)))
            .andExpect(status().isOk());

        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenCliente)
                .content(pedido(DEVOLUCAO_5, null, "Chego às 10h")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.observacao").value("Chego às 10h"))
            .andExpect(jsonPath("$.valorTotal").value(1075.00))
            .andExpect(jsonPath("$.adicionais[0].valorTotal").value(75.00));
        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(cadeirinha), "Chego às 11h")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.observacao").value("Chego às 11h"))
            .andExpect(jsonPath("$.valorTotal").value(1075.00));
    }

    // Trocar a lista de adicionais é uma nova cotação
    @Test
    void trocarOsAdicionaisRecalcula() throws Exception {
        Long cadeirinha = criarAdicional(tokenDono, "Cadeirinha infantil", "15.00", "POR_DIA");
        Long motorista = criarAdicional(tokenDono, "Motorista extra", "50.00", "POR_ALUGUEL");
        Long id = idDe(mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(cadeirinha), null)))
            .andReturn().getResponse().getContentAsString());

        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(motorista), null)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valorAdicionais").value(50.00))
            .andExpect(jsonPath("$.valorTotal").value(1050.00))
            .andExpect(jsonPath("$.adicionais.length()").value(1))
            .andExpect(jsonPath("$.adicionais[0].nome").value("Motorista extra"));

        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(), null)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valorAdicionais").value(0.00))
            .andExpect(jsonPath("$.valorTotal").value(1000.00))
            .andExpect(jsonPath("$.adicionais.length()").value(0));

        PedidoAluguel salvo = transacao.execute(t -> {
            PedidoAluguel p = pedidos.findById(id).orElseThrow();
            p.getAdicionais().size();
            return p;
        });
        assertThat(salvo.getAdicionais()).isEmpty();
        assertThat(salvo.getValorTotal()).isEqualByComparingTo("1000.00");
    }

    @Test
    void trocarParaUmAdicionalInativoDa400() throws Exception {
        Long cadeirinha = criarAdicional(tokenDono, "Cadeirinha infantil", "15.00", "POR_DIA");
        Long gps = criarAdicional(tokenDono, "GPS", "5.00", "POR_DIA");
        desativar(gps);
        Long id = idDe(mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(cadeirinha), null)))
            .andReturn().getResponse().getContentAsString());

        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(cadeirinha, gps), null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Adicional indisponível"));
    }

    // Só as datas mudam (sem a lista) e o adicional foi desativado depois: continua no pedido, com o preço gravado
    @Test
    void mudarSoAsDatasMantemAdicionalDesativadoComOPrecoGravado() throws Exception {
        Long cadeirinha = criarAdicional(tokenDono, "Cadeirinha infantil", "15.00", "POR_DIA");
        Long id = idDe(mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(cadeirinha), null)))
            .andReturn().getResponse().getContentAsString());
        mvc.perform(comToken(put("/api/locadora/adicionais/" + cadeirinha), tokenDono)
                .content(adicional("Cadeirinha infantil", "30.00", "POR_DIA", false)))
            .andExpect(status().isOk());

        // 7 × 200 = 1.400; cadeirinha 7 × 15 (preço gravado, não os 30 de agora) = 105; total 1.505
        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenCliente)
                .content(pedido(DEVOLUCAO_7, null, null)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valorAdicionais").value(105.00))
            .andExpect(jsonPath("$.valorTotal").value(1505.00))
            .andExpect(jsonPath("$.adicionais.length()").value(1))
            .andExpect(jsonPath("$.adicionais[0].nome").value("Cadeirinha infantil"))
            .andExpect(jsonPath("$.adicionais[0].valorTotal").value(105.00));

        // Mandando a lista com o desativado, a validação continua
        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(cadeirinha), null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Adicional indisponível"));
    }

    // Lista nula, adicional por aluguel e desconto de semana: o adicional não muda e o desconto não o atinge
    @Test
    void mudarSoAsDatasComAdicionalPorAluguelEDescontoDeSemana() throws Exception {
        Long motorista = criarAdicional(tokenDono, "Motorista extra", "50.00", "POR_ALUGUEL");
        Long id = idDe(mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCliente)
                .content(pedido(DEVOLUCAO_5, List.of(motorista), null)))
            .andReturn().getResponse().getContentAsString());
        locadora.setDescontoSemanaPct(10);
        locadoras.save(locadora);

        // 7 × 200 = 1.400; 10% = 140; motorista 50 (uma vez, sem desconto); total 1.400 − 140 + 50 = 1.310
        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenCliente)
                .content(pedido(DEVOLUCAO_7, null, null)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.descontoPct").value(10))
            .andExpect(jsonPath("$.valorDesconto").value(140.00))
            .andExpect(jsonPath("$.valorAdicionais").value(50.00))
            .andExpect(jsonPath("$.valorTotal").value(1310.00))
            .andExpect(jsonPath("$.adicionais.length()").value(1))
            .andExpect(jsonPath("$.adicionais[0].valorTotal").value(50.00));
    }

    // ===================== Ajudantes =====================

    private Long criarAdicional(String token, String nome, String valor, String cobranca) throws Exception {
        String resposta = mvc.perform(comToken(post("/api/locadora/adicionais"), token)
                .content(adicional(nome, valor, cobranca, true)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return idDe(resposta);
    }

    private void desativar(Long id) {
        Adicional a = adicionais.findById(id).orElseThrow();
        a.setAtivo(false);
        adicionais.save(a);
    }

    private static Long idDe(String json) {
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private static String adicional(String nome, String valor, String cobranca, boolean ativo) {
        return "{\"nome\":\"" + nome + "\",\"valor\":" + valor + ",\"cobranca\":\"" + cobranca + "\",\"ativo\":"
                + ativo + "}";
    }

    private String pedido(String devolucao, List<Long> ids, String observacao) {
        return "{\"automovelId\":" + carro.getId() + ",\"retirada\":\"" + RETIRADA + "\",\"devolucao\":\""
                + devolucao + "\"" + (ids == null ? "" : ",\"adicionais\":" + ids)
                + (observacao == null ? "" : ",\"observacao\":\"" + observacao + "\"") + "}";
    }

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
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

    private Cliente cliente(Locadora l) {
        Cliente c = new Cliente();
        c.setNome("Ana");
        c.setCpf("12345678900");
        c.setCelular("31988887777");
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(l);
        return clientes.save(c);
    }

    private static Automovel carro(Locadora l) {
        Automovel a = new Automovel();
        a.setLocadora(l);
        a.setMarca("Chevrolet");
        a.setModelo("Onix");
        a.setAno(2024);
        a.setCor("Branco");
        a.setPlaca("ADC1A11");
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
}

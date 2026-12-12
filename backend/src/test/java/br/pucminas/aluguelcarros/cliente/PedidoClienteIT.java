package br.pucminas.aluguelcarros.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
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
import br.pucminas.aluguelcarros.model.ModoAprovacao;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.RegraCombustivel;
import br.pucminas.aluguelcarros.model.SituacaoCliente;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.LimiteDeTentativas;
import br.pucminas.aluguelcarros.seguranca.RelogioConfig;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTeste;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTesteConfig;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/**
 * Sem @Transactional: o teste de concorrência precisa de transações de verdade em cada thread.
 * Os dados são apagados no fim de cada teste.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class PedidoClienteIT {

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
    @Autowired LimiteDeTentativas limite;

    Locadora locadoraA;
    Locadora locadoraB;
    Automovel onix;
    Cliente ana;
    Cliente bruno;
    String tokenAna;
    String tokenBruno;

    @BeforeEach
    void criarDados() {
        Instant agora = AGORA.atZone(RelogioConfig.FUSO).toInstant();
        relogio.deslocar(Duration.between(Instant.now(), agora));

        locadoraA = locadoras.save(locadora("Pedidos A", "pedidos-a", "33333333000133"));
        locadoraB = locadoras.save(locadora("Pedidos B", "pedidos-b", "44444444000144"));
        onix = automoveis.save(carro(locadoraA, 1, "Onix", "219.00", true, "AAA1A11"));
        ana = clientes.save(cliente(locadoraA, "Ana", "12345678900"));
        bruno = clientes.save(cliente(locadoraA, "Bruno", "98765432100"));
        tokenAna = tokens.gerar(ana);
        tokenBruno = tokens.gerar(bruno);
    }

    @AfterEach
    void apagarDados() {
        relogio.voltarAoNormal();
        limite.limpar();
        List<Long> minhas = List.of(locadoraA.getId(), locadoraB.getId());
        pedidos.deleteAll(pedidos.findAll().stream().filter(p -> minhas.contains(p.getLocadora().getId())).toList());
        clientes.deleteAll(clientes.findAll().stream().filter(c -> minhas.contains(c.getLocadora().getId())).toList());
        automoveis.deleteAll(automoveis.findAll().stream().filter(a -> minhas.contains(a.getLocadora().getId())).toList());
        locadoras.deleteAllById(minhas);
    }

    @Test
    void criaPedidoComTotalCongelado() throws Exception {
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), "2026-12-12T09:00", "2026-12-14T09:00", "Chego às 9h")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.automovelId").value(onix.getId()))
            .andExpect(jsonPath("$.automovelDescricao").value("Chevrolet Onix"))
            .andExpect(jsonPath("$.numeroFrota").value(1))
            .andExpect(jsonPath("$.categoria").value("HATCH"))
            .andExpect(jsonPath("$.quantidadeDiarias").value(2))
            .andExpect(jsonPath("$.valorDiaria").value(219.00))
            .andExpect(jsonPath("$.valorTotal").value(438.00))
            .andExpect(jsonPath("$.status").value("EM_ANALISE"))
            .andExpect(jsonPath("$.observacao").value("Chego às 9h"))
            .andExpect(jsonPath("$.criadoEm").value(org.hamcrest.Matchers.startsWith("2026-11-24T10:00")))
            .andExpect(jsonPath("$.clienteNome").doesNotExist())
            .andExpect(jsonPath("$.clienteCpf").doesNotExist());

        PedidoAluguel salvo = pedidos.findByClienteIdOrderByIdDesc(ana.getId()).getFirst();
        assertThat(salvo.getLocadora().getId()).isEqualTo(locadoraA.getId());

        onix.setValorDiaria(new BigDecimal("300.00"));
        automoveis.save(onix);

        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenAna))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].valorDiaria").value(219.00))
            .andExpect(jsonPath("$[0].valorTotal").value(438.00));
    }

    @Test
    void recusaConflitoComMensagem() throws Exception {
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), "2026-12-13T09:00", "2026-12-15T09:00", null)))
            .andExpect(status().isCreated());

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenBruno)
                .content(pedido(onix.getId(), "2026-12-13T09:00", "2026-12-15T09:00", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Este carro não está livre nessas datas. Livre a partir de 17/12."));
    }

    @Test
    void doisPedidosSimultaneosSoUmPassa() throws Exception {
        String corpo = pedido(onix.getId(), "2026-12-13T09:00", "2026-12-15T09:00", null);
        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> respostas = new ArrayList<>();
            for (String token : List.of(tokenAna, tokenBruno)) {
                respostas.add(threads.submit(() -> {
                    largada.await();
                    return mvc.perform(comToken(post("/api/cliente/pedidos"), token).content(corpo))
                            .andReturn().getResponse().getStatus();
                }));
            }
            largada.countDown();
            List<Integer> status = new ArrayList<>();
            for (Future<Integer> r : respostas) {
                status.add(r.get(30, TimeUnit.SECONDS));
            }
            Collections.sort(status);
            assertThat(status).containsExactly(201, 400);
        } finally {
            threads.shutdownNow();
        }
    }

    @Test
    void alterarMantendoDatasNaoConflitaConsigoMesmo() throws Exception {
        Long id = criar(tokenAna, "2026-12-13T09:00", "2026-12-15T09:00");
        onix.setValorDiaria(new BigDecimal("250.00"));
        automoveis.save(onix);

        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenAna)
                .content(pedido(onix.getId(), "2026-12-13T09:00", "2026-12-15T09:00", "Mudei a observação")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.observacao").value("Mudei a observação"))
            // Mesmo carro e mesmas datas: o preço gravado fica (Ruling da Task 3), mesmo com a diária nova
            .andExpect(jsonPath("$.valorDiaria").value(219.00))
            .andExpect(jsonPath("$.valorTotal").value(438.00));
    }

    @Test
    void alterarParaDatasOcupadasRecusa() throws Exception {
        criar(tokenAna, "2026-12-13T09:00", "2026-12-15T09:00");
        Long id = criar(tokenBruno, "2026-12-20T09:00", "2026-12-22T09:00");

        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenBruno)
                .content(pedido(onix.getId(), "2026-12-14T09:00", "2026-12-16T09:00", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Este carro não está livre nessas datas. Livre a partir de 17/12."));
    }

    @Test
    void soAlteraEmAnalise() throws Exception {
        Long id = criar(tokenAna, "2026-12-13T09:00", "2026-12-15T09:00");
        mudarStatus(id, StatusPedido.APROVADO);

        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenAna)
                .content(pedido(onix.getId(), "2026-12-13T09:00", "2026-12-15T09:00", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Só é possível modificar pedidos em análise"));
    }

    @Test
    void carroInativoRecusa() throws Exception {
        Automovel inativo = automoveis.save(carro(locadoraA, 2, "Argo", "200.00", false, "BBB2B22"));

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(inativo.getId(), "2026-12-13T09:00", "2026-12-15T09:00", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Este carro não está disponível para aluguel"));
    }

    @Test
    void carroDeOutraLocadoraDa404() throws Exception {
        Automovel deB = automoveis.save(carro(locadoraB, 1, "Polo", "250.00", true, "CCC3C33"));

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(deB.getId(), "2026-12-13T09:00", "2026-12-15T09:00", null)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensagem").value("Automóvel não encontrado"));
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(999999L, "2026-12-13T09:00", "2026-12-15T09:00", null)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensagem").value("Automóvel não encontrado"));
    }

    @Test
    void retiradaNoPassadoRecusa() throws Exception {
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), "2026-11-24T09:59", "2026-11-26T09:00", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A retirada não pode ser no passado"));
    }

    @Test
    void camposObrigatoriosFaltandoDa400() throws Exception {
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content("{\"automovelId\":" + onix.getId() + ",\"devolucao\":\"2026-12-15T09:00\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("retirada: Informe a data de retirada"));
    }

    @Test
    void observacaoLongaDemaisRecusa() throws Exception {
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), "2026-12-13T09:00", "2026-12-15T09:00", "a".repeat(501))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString("500 caracteres")));
    }

    @Test
    void dataMalFormatadaRecusa() throws Exception {
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content("{\"automovelId\":" + onix.getId()
                        + ",\"retirada\":\"12/12/2026\",\"devolucao\":\"2026-12-15T09:00\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Dados inválidos na requisição"));
    }

    @Test
    void naoVePedidoDeOutroCliente() throws Exception {
        Long id = criar(tokenAna, "2026-12-13T09:00", "2026-12-15T09:00");

        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenBruno)
                .content(pedido(onix.getId(), "2026-12-13T09:00", "2026-12-15T09:00", null)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensagem").value("Pedido não encontrado"));
        mvc.perform(comToken(patch("/api/cliente/pedidos/" + id + "/cancelar"), tokenBruno))
            .andExpect(status().isNotFound());
        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenBruno))
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void cancelaEmAnaliseELiberaOCarro() throws Exception {
        Long id = criar(tokenAna, "2026-12-13T09:00", "2026-12-15T09:00");

        mvc.perform(comToken(patch("/api/cliente/pedidos/" + id + "/cancelar"), tokenAna))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELADO"));
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenBruno)
                .content(pedido(onix.getId(), "2026-12-13T09:00", "2026-12-15T09:00", null)))
            .andExpect(status().isCreated());
    }

    @Test
    void soCancelaEmAnalise() throws Exception {
        Long id = criar(tokenAna, "2026-12-13T09:00", "2026-12-15T09:00");
        mudarStatus(id, StatusPedido.APROVADO);

        mvc.perform(comToken(patch("/api/cliente/pedidos/" + id + "/cancelar"), tokenAna))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Só é possível cancelar pedidos em análise"));
    }

    @Test
    void semTokenDa401() throws Exception {
        mvc.perform(get("/api/cliente/pedidos")).andExpect(status().isUnauthorized());
    }

    @Test
    void perfilMostraEAlteraDados() throws Exception {
        mvc.perform(comToken(get("/api/cliente/perfil"), tokenAna))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Ana"))
            .andExpect(jsonPath("$.cpf").value("12345678900"))
            .andExpect(jsonPath("$.celular").value("31988887777"));

        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna)
                .content("{\"nome\":\"Ana Souza\",\"celular\":\"(31) 97777-6666\",\"senhaAtual\":\"segredo123\",\"senhaNova\":\"novasenha\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Ana Souza"))
            .andExpect(jsonPath("$.celular").value("31977776666"));

        Cliente salvo = clientes.findById(ana.getId()).orElseThrow();
        assertThat(encoder.matches("novasenha", salvo.getSenha())).isTrue();
    }

    @Test
    void perfilComCelularOuSenhaForaDoLimiteDa400() throws Exception {
        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna)
                .content("{\"nome\":\"Ana\",\"celular\":\"" + "9".repeat(25) + "\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Celular deve ter DDD e número (10 ou 11 dígitos)"));
        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna)
                .content("{\"nome\":\"Ana\",\"celular\":\"31988887777\",\"senhaAtual\":\"segredo123\",\"senhaNova\":\"" + "a".repeat(80) + "\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").exists());
    }

    @Test
    void perfilSemSenhaNovaMantemSenhaESenhaCurtaRecusa() throws Exception {
        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna)
                .content("{\"nome\":\"Ana\",\"celular\":\"31988887777\"}"))
            .andExpect(status().isOk());
        assertThat(encoder.matches("segredo123", clientes.findById(ana.getId()).orElseThrow().getSenha())).isTrue();

        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna)
                .content("{\"nome\":\"Ana\",\"celular\":\"31988887777\",\"senhaAtual\":\"segredo123\",\"senhaNova\":\"12345\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha precisa ter pelo menos 6 caracteres"));
    }

    @Test
    void senhaNovaIgualAAtualDa400() throws Exception {
        String hashAntes = clientes.findById(ana.getId()).orElseThrow().getSenha();
        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna)
                .content("{\"nome\":\"Ana\",\"celular\":\"31988887777\",\"senhaAtual\":\"segredo123\",\"senhaNova\":\"segredo123\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha nova precisa ser diferente da atual"));
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSenha()).isEqualTo(hashAntes);
    }

    private static final String SENHA_ATUAL = "{\"senhaAtual\":\"segredo123\"}";

    private static String perfil(String senhaAtual, String senhaNova) {
        return "{\"nome\":\"Ana\",\"celular\":\"31988887777\""
                + (senhaAtual == null ? "" : ",\"senhaAtual\":\"" + senhaAtual + "\"")
                + (senhaNova == null ? "" : ",\"senhaNova\":\"" + senhaNova + "\"") + "}";
    }

    @Test
    void trocarSenhaSemASenhaAtualDa400ENaoTroca() throws Exception {
        String hashAntes = clientes.findById(ana.getId()).orElseThrow().getSenha();
        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna).content(perfil(null, "novasenha")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe a senha atual."));
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSenha()).isEqualTo(hashAntes);
    }

    @Test
    void trocarSenhaComASenhaAtualErradaDa400ENaoTroca() throws Exception {
        String hashAntes = clientes.findById(ana.getId()).orElseThrow().getSenha();
        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna).content(perfil("errada123", "novasenha")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha atual não confere."));
        assertThat(clientes.findById(ana.getId()).orElseThrow().getSenha()).isEqualTo(hashAntes);
    }

    @Test
    void trocarSenhaComASenhaAtualCertaTroca() throws Exception {
        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna).content(perfil("segredo123", "novasenha")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty());
        assertThat(encoder.matches("novasenha", clientes.findById(ana.getId()).orElseThrow().getSenha())).isTrue();
    }

    @Test
    void alterarSoNomeECelularNaoPedeSenha() throws Exception {
        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna).content(perfil(null, null)))
            .andExpect(status().isOk());
    }

    @Test
    void aSextaSenhaAtualErradaDoClienteDa429() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna).content(perfil("errada123", "novasenha")))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(comToken(put("/api/cliente/perfil"), tokenAna).content(perfil("errada123", "novasenha")))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.mensagem").value("Muitas tentativas. Espere 15 minutos e tente de novo."));
        // Bloqueado: nem a senha certa passa, e o mesmo vale para excluir a conta
        mvc.perform(comToken(delete("/api/cliente/perfil"), tokenAna).content(SENHA_ATUAL))
            .andExpect(status().isTooManyRequests());
        assertThat(clientes.findById(ana.getId())).isPresent();
    }

    @Test
    void excluirContaSemSenhaOuComSenhaErradaRecusa() throws Exception {
        mvc.perform(comToken(delete("/api/cliente/perfil"), tokenAna))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe a senha atual."));
        mvc.perform(comToken(delete("/api/cliente/perfil"), tokenAna).content("{\"senhaAtual\":\"errada123\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha atual não confere."));
        assertThat(clientes.findById(ana.getId())).isPresent();
    }

    @Test
    void excluirContaComAluguelEmAndamentoRecusa() throws Exception {
        criar(tokenAna, "2026-12-13T09:00", "2026-12-15T09:00");

        mvc.perform(comToken(delete("/api/cliente/perfil"), tokenAna).content(SENHA_ATUAL))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Você tem um aluguel em andamento"));
    }

    @Test
    void excluirContaSemAluguelEmAndamentoApagaClienteEPedidos() throws Exception {
        Long id = criar(tokenAna, "2026-12-13T09:00", "2026-12-15T09:00");
        mudarStatus(id, StatusPedido.CANCELADO);

        mvc.perform(comToken(delete("/api/cliente/perfil"), tokenAna).content(SENHA_ATUAL))
            .andExpect(status().isNoContent());

        assertThat(clientes.findById(ana.getId())).isEmpty();
        assertThat(pedidos.findById(id)).isEmpty();
    }

    private static final String PEDIDO_PADRAO_RETIRADA = "2026-12-12T09:00";
    private static final String PEDIDO_PADRAO_DEVOLUCAO = "2026-12-14T09:00";

    @Test
    void clienteBloqueadoNaoPede() throws Exception {
        ana.setSituacao(SituacaoCliente.BLOQUEADO);
        clientes.save(ana);
        long antes = pedidos.count();

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), PEDIDO_PADRAO_RETIRADA, PEDIDO_PADRAO_DEVOLUCAO, null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Seu cadastro está bloqueado. Fale com a locadora pelo WhatsApp."));
        assertThat(pedidos.count()).isEqualTo(antes);
    }

    @Test
    void regrasExigemAceite() throws Exception {
        locadoraA.setRegrasAluguel("Devolver com o tanque cheio.");
        locadoras.save(locadoraA);

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), PEDIDO_PADRAO_RETIRADA, PEDIDO_PADRAO_DEVOLUCAO, null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Aceite as regras de aluguel da locadora para enviar o pedido"));

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedidoComAceite(onix.getId(), PEDIDO_PADRAO_RETIRADA, PEDIDO_PADRAO_DEVOLUCAO, true)))
            .andExpect(status().isCreated());
    }

    // Foco 2: o pedido guarda as regras do momento; mudar a regra da locadora depois não muda o pedido
    @Test
    void pedidoGuardaORetratoDasRegras() throws Exception {
        locadoraA.setRegraCombustivel(RegraCombustivel.TANQUE_CHEIO);
        locadoraA.setKmLivre(false);
        locadoraA.setKmLimiteDia(200);
        locadoraA.setValorKmExcedente(new BigDecimal("0.80"));
        locadoraA.setFranquiaSeguro(new BigDecimal("2000.00"));
        locadoraA.setTaxaAtrasoHora(new BigDecimal("25.00"));
        locadoras.save(locadoraA);

        Long id = criar(tokenAna, PEDIDO_PADRAO_RETIRADA, PEDIDO_PADRAO_DEVOLUCAO);

        Locadora mudada = locadoras.findById(locadoraA.getId()).orElseThrow();
        mudada.setRegraCombustivel(RegraCombustivel.SEM_REGRA);
        mudada.setKmLivre(true);
        mudada.setKmLimiteDia(null);
        mudada.setValorKmExcedente(null);
        mudada.setFranquiaSeguro(new BigDecimal("9000.00"));
        mudada.setTaxaAtrasoHora(null);
        locadoras.save(mudada);

        PedidoAluguel salvo = pedidos.findById(id).orElseThrow();
        assertThat(salvo.getRegraCombustivel()).isEqualTo(RegraCombustivel.TANQUE_CHEIO);
        assertThat(salvo.getKmLimiteDia()).isEqualTo(200);
        assertThat(salvo.getValorKmExcedente()).isEqualByComparingTo("0.80");
        assertThat(salvo.getFranquiaSeguro()).isEqualByComparingTo("2000.00");
        assertThat(salvo.getTaxaAtrasoHora()).isEqualByComparingTo("25.00");
    }

    @Test
    void pedidoDeLocadoraComKmLivreNaoGuardaLimite() throws Exception {
        Long id = criar(tokenAna, PEDIDO_PADRAO_RETIRADA, PEDIDO_PADRAO_DEVOLUCAO);
        PedidoAluguel salvo = pedidos.findById(id).orElseThrow();
        assertThat(salvo.getRegraCombustivel()).isEqualTo(RegraCombustivel.MESMO_NIVEL);
        assertThat(salvo.getKmLimiteDia()).isNull();
        assertThat(salvo.getValorKmExcedente()).isNull();
        assertThat(salvo.getFranquiaSeguro()).isNull();
        assertThat(salvo.getTaxaAtrasoHora()).isNull();
    }

    // Foco 1: o pedido grava o mesmo total que a vitrine mostrou, com e sem desconto
    @Test
    void pedidoGravaOMesmoTotalDaVitrine() throws Exception {
        String[][] periodos = {
            {"2026-12-12T09:00", "2026-12-18T09:00"}, // 6 diárias: sem desconto
            {"2026-12-12T09:00", "2026-12-19T09:00"}, // 7 diárias: desconto da semana
            {"2026-12-12T09:00", "2027-01-11T09:00"}, // 30 diárias: desconto do mês
        };
        locadoraA.setDescontoSemanaPct(10);
        locadoraA.setDescontoMesPct(15);
        locadoras.save(locadoraA);
        onix.setValorDiaria(new BigDecimal("100.35"));
        automoveis.save(onix);

        for (String[] periodo : periodos) {
            String vitrine = mvc.perform(get("/api/l/pedidos-a/automoveis/" + onix.getId())
                    .param("retirada", periodo[0]).param("devolucao", periodo[1]))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
            Long id = criar(tokenAna, periodo[0], periodo[1]);
            PedidoAluguel salvo = pedidos.findById(id).orElseThrow();
            assertThat(salvo.getValorTotal()).isEqualByComparingTo(campo(vitrine, "$.valorTotal"));
            assertThat(salvo.getValorDesconto()).isEqualByComparingTo(campo(vitrine, "$.valorDesconto"));
            assertThat(salvo.getDescontoPct()).isEqualTo((Integer) JsonPath.read(vitrine, "$.descontoPct"));
            assertThat(salvo.getFaixaDescontoDias()).isEqualTo((Integer) JsonPath.read(vitrine, "$.faixaDescontoDias"));
            mudarStatus(id, StatusPedido.CANCELADO);
        }
        PedidoAluguel trinta = pedidos.findByClienteIdOrderByIdDesc(ana.getId()).getFirst();
        // 30 × 100,35 = 3010,50; 15% = 451,575 -> 451,58
        assertThat(trinta.getDescontoPct()).isEqualTo(15);
        assertThat(trinta.getValorDesconto()).isEqualByComparingTo("451.58");
        assertThat(trinta.getValorTotal()).isEqualByComparingTo("2558.92");
        assertThat(trinta.getFaixaDescontoDias()).isEqualTo(30);

        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenAna))
            .andExpect(jsonPath("$[0].descontoPct").value(15))
            .andExpect(jsonPath("$[0].valorDesconto").value(451.58))
            .andExpect(jsonPath("$[0].valorTotal").value(2558.92))
            .andExpect(jsonPath("$[0].faixaDescontoDias").value(30))
            .andExpect(jsonPath("$[2].descontoPct").value(0))
            .andExpect(jsonPath("$[2].valorDesconto").value(0))
            .andExpect(jsonPath("$[2].faixaDescontoDias").value((Object) null));
    }

    // Foco 1: mudar o desconto da locadora depois não muda os pedidos que já existem
    @Test
    void pedidoAntigoNaoMudaComODescontoNovo() throws Exception {
        Long semDesconto = criar(tokenAna, "2026-12-12T09:00", "2026-12-19T09:00");
        locadoraA.setDescontoSemanaPct(10);
        locadoras.save(locadoraA);
        Long comDesconto = criar(tokenBruno, "2027-01-12T09:00", "2027-01-19T09:00");
        Locadora mudada = locadoras.findById(locadoraA.getId()).orElseThrow();
        mudada.setDescontoSemanaPct(30);
        locadoras.save(mudada);

        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenAna))
            .andExpect(jsonPath("$[0].id").value(semDesconto))
            .andExpect(jsonPath("$[0].descontoPct").value(0))
            .andExpect(jsonPath("$[0].valorTotal").value(1533.00));
        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenBruno))
            .andExpect(jsonPath("$[0].id").value(comDesconto))
            .andExpect(jsonPath("$[0].descontoPct").value(10))
            .andExpect(jsonPath("$[0].valorDesconto").value(153.30))
            .andExpect(jsonPath("$[0].valorTotal").value(1379.70));
    }

    // As regras, os descontos e a chave Pix da locadora A não vazam para a vitrine nem para o pedido da B
    @Test
    void regrasDescontosEPixDaLocadoraANaoApareceNaVitrineNemNoPedidoDaB() throws Exception {
        locadoraA.setRegraCombustivel(RegraCombustivel.TANQUE_CHEIO);
        locadoraA.setKmLivre(false);
        locadoraA.setKmLimiteDia(200);
        locadoraA.setValorKmExcedente(new BigDecimal("0.80"));
        locadoraA.setFranquiaSeguro(new BigDecimal("2000.00"));
        locadoraA.setTaxaAtrasoHora(new BigDecimal("25.00"));
        locadoraA.setDescontoSemanaPct(10);
        locadoraA.setDescontoMesPct(20);
        locadoraA.setChavePix("pix@locadora-a.com");
        locadoras.save(locadoraA);
        Automovel polo = automoveis.save(carro(locadoraB, 1, "Polo", "100.00", true, "CCC3C33"));
        Cliente carla = clientes.save(cliente(locadoraB, "Carla", "11122233344"));
        String tokenCarla = tokens.gerar(carla);

        // Vitrine da B: regras padrão, sem desconto (7 diárias) e nada da A
        String vitrineB = mvc.perform(get("/api/l/pedidos-b"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.regras.combustivel").value("MESMO_NIVEL"))
            .andExpect(jsonPath("$.regras.kmLivre").value(true))
            .andExpect(jsonPath("$.regras.kmLimiteDia").value((Object) null))
            .andExpect(jsonPath("$.regras.valorKmExcedente").value((Object) null))
            .andExpect(jsonPath("$.regras.franquiaSeguro").value((Object) null))
            .andExpect(jsonPath("$.regras.taxaAtrasoHora").value((Object) null))
            .andReturn().getResponse().getContentAsString();
        assertThat(vitrineB).doesNotContain("pix@locadora-a.com");

        String carroB = mvc.perform(get("/api/l/pedidos-b/automoveis/" + polo.getId())
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-19T09:00"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.descontoPct").value(0))
            .andExpect(jsonPath("$.valorTotal").value(700.00))
            .andReturn().getResponse().getContentAsString();
        assertThat(carroB).doesNotContain("pix@locadora-a.com");

        // Pedido na B: sem desconto e com as regras padrão gravadas
        Long id = mvc.perform(comToken(post("/api/cliente/pedidos"), tokenCarla)
                .content(pedido(polo.getId(), "2026-12-12T09:00", "2026-12-19T09:00", null)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.descontoPct").value(0))
            .andExpect(jsonPath("$.valorTotal").value(700.00))
            .andExpect(jsonPath("$.regras.kmLivre").value(true))
            .andExpect(jsonPath("$.regras.kmLimiteDia").value((Object) null))
            .andExpect(jsonPath("$.regras.franquiaSeguro").value((Object) null))
            .andExpect(jsonPath("$.chavePix").value((Object) null))
            .andReturn().getResponse().getContentAsString().transform(c -> ((Number) JsonPath.read(c, "$.id")).longValue());
        PedidoAluguel salvo = pedidos.findById(id).orElseThrow();
        assertThat(salvo.getLocadora().getId()).isEqualTo(locadoraB.getId());
        assertThat(salvo.getRegraCombustivel()).isEqualTo(RegraCombustivel.MESMO_NIVEL);
        assertThat(salvo.getKmLimiteDia()).isNull();
        assertThat(salvo.getValorKmExcedente()).isNull();
        assertThat(salvo.getFranquiaSeguro()).isNull();
        assertThat(salvo.getTaxaAtrasoHora()).isNull();
        assertThat(salvo.getDescontoPct()).isZero();
        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenCarla))
            .andExpect(jsonPath("$[0].chavePix").value((Object) null));
    }

    // Só o desconto da semana e 30+ diárias: o pedido grava a faixa 7, que é a que deu o desconto
    @Test
    void pedidoGravaAFaixaQueDeuODesconto() throws Exception {
        locadoraA.setDescontoSemanaPct(10);
        locadoras.save(locadoraA);
        Long id = criar(tokenAna, "2026-12-12T09:00", "2027-01-11T09:00");
        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenAna))
            .andExpect(jsonPath("$[0].id").value(id))
            .andExpect(jsonPath("$[0].quantidadeDiarias").value(30))
            .andExpect(jsonPath("$[0].descontoPct").value(10))
            .andExpect(jsonPath("$[0].faixaDescontoDias").value(7));
    }

    // Alterar só a observação mantém o preço gravado, mesmo que a locadora tenha tirado o desconto
    @Test
    void alterarSoAObservacaoMantemOPreco() throws Exception {
        locadoraA.setDescontoSemanaPct(10);
        locadoras.save(locadoraA);
        Long id = criar(tokenAna, "2026-12-12T09:00", "2026-12-19T09:00");
        Locadora mudada = locadoras.findById(locadoraA.getId()).orElseThrow();
        mudada.setDescontoSemanaPct(null);
        locadoras.save(mudada);
        Automovel carro = automoveis.findById(onix.getId()).orElseThrow();
        carro.setValorDiaria(new BigDecimal("300.00"));
        automoveis.save(carro);

        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenAna)
                .content(pedido(onix.getId(), "2026-12-12T09:00", "2026-12-19T09:00", "Chego às 10h")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.observacao").value("Chego às 10h"))
            .andExpect(jsonPath("$.valorDiaria").value(219.00))
            .andExpect(jsonPath("$.descontoPct").value(10))
            .andExpect(jsonPath("$.faixaDescontoDias").value(7))
            .andExpect(jsonPath("$.valorDesconto").value(153.30))
            .andExpect(jsonPath("$.valorTotal").value(1379.70));
    }

    // Mudar as datas é uma nova cotação: diária e desconto atuais, igual à vitrine
    @Test
    void alterarAsDatasRecota() throws Exception {
        Long id = criar(tokenAna, "2026-12-12T09:00", "2026-12-18T09:00");
        locadoraA.setDescontoSemanaPct(10);
        locadoras.save(locadoraA);

        mvc.perform(comToken(put("/api/cliente/pedidos/" + id), tokenAna)
                .content(pedido(onix.getId(), "2026-12-12T09:00", "2026-12-19T09:00", null)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.quantidadeDiarias").value(7))
            .andExpect(jsonPath("$.descontoPct").value(10))
            .andExpect(jsonPath("$.faixaDescontoDias").value(7))
            .andExpect(jsonPath("$.valorDesconto").value(153.30))
            .andExpect(jsonPath("$.valorTotal").value(1379.70));
    }

    private static String campo(String json, String caminho) {
        return String.valueOf((Object) JsonPath.read(json, caminho));
    }

    @Test
    void semRegrasNaoExigeAceite() throws Exception {
        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), PEDIDO_PADRAO_RETIRADA, PEDIDO_PADRAO_DEVOLUCAO, null)))
            .andExpect(status().isCreated());
    }

    @Test
    void modoClienteClienteAprovadoSaiAprovado() throws Exception {
        configurar(ModoAprovacao.POR_CLIENTE, SituacaoCliente.APROVADO, false);

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), PEDIDO_PADRAO_RETIRADA, PEDIDO_PADRAO_DEVOLUCAO, null)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("APROVADO"))
            .andExpect(jsonPath("$.parecer").value("Aprovado automaticamente: cliente já aprovado"));
        PedidoAluguel salvo = pedidos.findByClienteIdOrderByIdDesc(ana.getId()).getFirst();
        assertThat(salvo.getAvaliadoPor()).isNull();
    }

    @Test
    void modoMistoCarroComAprovacaoPropriaFicaEmAnalise() throws Exception {
        configurar(ModoAprovacao.MISTO, SituacaoCliente.APROVADO, true);

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), PEDIDO_PADRAO_RETIRADA, PEDIDO_PADRAO_DEVOLUCAO, null)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("EM_ANALISE"));
    }

    @Test
    void modoClienteClienteNovoFicaEmAnalise() throws Exception {
        configurar(ModoAprovacao.POR_CLIENTE, SituacaoCliente.AGUARDANDO, false);

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), PEDIDO_PADRAO_RETIRADA, PEDIDO_PADRAO_DEVOLUCAO, null)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("EM_ANALISE"));
    }

    @Test
    void perfilMostraSituacao() throws Exception {
        mvc.perform(comToken(get("/api/cliente/perfil"), tokenAna))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacao").value("AGUARDANDO"));
    }

    @Test
    void pedidoMostraCaucaoDoCarro() throws Exception {
        onix.setCaucao(new BigDecimal("500.00"));
        automoveis.save(onix);

        mvc.perform(comToken(post("/api/cliente/pedidos"), tokenAna)
                .content(pedido(onix.getId(), PEDIDO_PADRAO_RETIRADA, PEDIDO_PADRAO_DEVOLUCAO, null)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.caucao").value(500.00));
    }

    private void configurar(ModoAprovacao modo, SituacaoCliente situacao, boolean aprovacaoPropria) {
        locadoraA.setModoAprovacao(modo);
        locadoras.save(locadoraA);
        ana.setSituacao(situacao);
        clientes.save(ana);
        onix.setAprovacaoPropria(aprovacaoPropria);
        automoveis.save(onix);
    }

    private static String pedidoComAceite(Long automovelId, String retirada, String devolucao, boolean aceitou) {
        return "{\"automovelId\":" + automovelId + ",\"retirada\":\"" + retirada + "\",\"devolucao\":\""
                + devolucao + "\",\"aceitouRegras\":" + aceitou + "}";
    }

    private Long criar(String token, String retirada, String devolucao) throws Exception {
        String resposta = mvc.perform(comToken(post("/api/cliente/pedidos"), token)
                .content(pedido(onix.getId(), retirada, devolucao, null)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return Long.valueOf(resposta.replaceAll("^\\{\"id\":(\\d+),.*$", "$1"));
    }

    private void mudarStatus(Long id, StatusPedido status) {
        PedidoAluguel p = pedidos.findById(id).orElseThrow();
        p.setStatus(status);
        pedidos.save(p);
    }

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private static String pedido(Long automovelId, String retirada, String devolucao, String observacao) {
        return "{\"automovelId\":" + automovelId + ",\"retirada\":\"" + retirada + "\",\"devolucao\":\"" + devolucao
                + "\"" + (observacao == null ? "" : ",\"observacao\":\"" + observacao + "\"") + "}";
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

    private static Automovel carro(Locadora locadora, int frota, String modelo, String diaria, boolean ativo,
            String placa) {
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
        a.setAtivo(ativo);
        a.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH));
        return a;
    }
}

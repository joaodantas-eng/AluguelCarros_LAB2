package br.pucminas.aluguelcarros.contrato;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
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

/** Assinaturas do cliente e da locadora, balcão, download e a trava da retirada. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class ContratoAssinaturaIT {

    // Dia da retirada: a trava do contrato é a única coisa que pode impedir a retirada
    private static final LocalDateTime AGORA = LocalDateTime.parse("2026-12-12T10:00");
    private static final String DADOS = "{\"endereco\":\"Rua das Palmeiras Azuis, 4321\",\"cnh\":\"12345678901\",\"rg\":\"MG1234567\"}";

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired ContratoRepository contratos;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;

    Locadora locadora;
    Locadora outra;
    Cliente ana;
    Funcionario atendente;
    PedidoAluguel pedido;
    String tokenAna;
    String tokenAtendente;
    String tokenOutra;

    @BeforeEach
    void criarDados() {
        definirAgora(AGORA);
        locadora = locadoras.save(locadora("Assina A", "assina-a", "61616161000161"));
        outra = locadoras.save(locadora("Assina B", "assina-b", "62626262000162"));
        Automovel carro = automoveis.save(carro(locadora));
        ana = clientes.save(cliente());
        tokenAna = tokens.gerar(ana);
        atendente = funcionario(locadora, "atendente@assina-a.com", PapelFuncionario.ATENDENTE);
        tokenAtendente = tokens.gerar(atendente);
        tokenOutra = tokens.gerar(funcionario(outra, "dono@assina-b.com", PapelFuncionario.DONO));
        pedido = pedidos.save(pedido(carro));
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

    @Test
    void fluxoCompleto() throws Exception {
        byte[] gerado = gerar();

        mvc.perform(enviarCliente(gerado))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Este contrato ainda não foi assinado"));

        byte[] doCliente = PdfAssinadoDeTeste.assinar(gerado);
        mvc.perform(enviarCliente(doCliente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacaoContrato").value("ASSINADO_CLIENTE"))
            .andExpect(jsonPath("$.codigoContrato").isNotEmpty())
            .andExpect(jsonPath("$.hashContrato").doesNotExist());

        // A equipe baixa a versão do cliente para assinar
        MvcResult versaoCliente = mvc.perform(comToken(get(rotaEquipe() + "?versao=cliente"), tokenAtendente))
            .andExpect(status().isOk()).andReturn();
        assertThat(versaoCliente.getResponse().getContentAsByteArray()).isEqualTo(doCliente);

        mvc.perform(enviarEquipe(doCliente, tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O contrato precisa ter a assinatura do cliente e a da locadora"));

        byte[] finalAssinado = PdfAssinadoDeTeste.assinar(doCliente);
        mvc.perform(enviarEquipe(finalAssinado, tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacaoContrato").value("COMPLETO"))
            .andExpect(jsonPath("$.hashContrato").value(ContratoService.sha256(finalAssinado)));

        MvcResult baixado = mvc.perform(comToken(get(rotaCliente()), tokenAna)).andExpect(status().isOk()).andReturn();
        assertThat(baixado.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(baixado.getResponse().getHeader("Cache-Control")).contains("private").contains("no-store");
        assertThat(baixado.getResponse().getContentAsByteArray()).isEqualTo(finalAssinado);

        ContratoLocacao c = contratos.findByPedidoId(pedido.getId()).orElseThrow();
        assertThat(c.getPdfGerado()).isNull();
        assertThat(c.getPdfCliente()).isNull();
        assertThat(c.getHashGerado()).isEqualTo(ContratoService.sha256(gerado));
        assertThat(c.getHashCliente()).isEqualTo(ContratoService.sha256(doCliente));
        assertThat(c.getClienteCpf()).isEqualTo("12345678900");
        assertThat(c.getClienteNome()).isEqualTo("Ana Souza");
        assertThat(c.getFinalEnviadoPorId()).isEqualTo(atendente.getId());
        assertThat(c.isConferidoPorCodigo()).isFalse();

        // Depois de completo, nada substitui o contrato
        mvc.perform(enviarCliente(doCliente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O contrato deste pedido já está completo"));
        mvc.perform(enviarEquipe(finalAssinado, tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O contrato deste pedido já está completo"));

        mvc.perform(comToken(patch("/api/locadora/pedidos/" + pedido.getId() + "/retirada"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RETIRADO"))
            .andExpect(jsonPath("$.situacaoContrato").value("COMPLETO"));
    }

    @Test
    void envioDoClienteDepoisDeCompletoNaoMudaOHashFinal() throws Exception {
        byte[] doCliente = PdfAssinadoDeTeste.assinar(gerar());
        mvc.perform(enviarCliente(doCliente)).andExpect(status().isOk());
        byte[] finalAssinado = PdfAssinadoDeTeste.assinar(doCliente);
        mvc.perform(enviarEquipe(finalAssinado, tokenAtendente)).andExpect(status().isOk());

        mvc.perform(enviarCliente(doCliente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O contrato deste pedido já está completo"));
        ContratoLocacao c = contratos.findByPedidoId(pedido.getId()).orElseThrow();
        assertThat(c.getSituacao()).isEqualTo(SituacaoContrato.COMPLETO);
        assertThat(c.getHashFinal()).isEqualTo(ContratoService.sha256(finalAssinado));
        assertThat(c.getPdfFinal()).isEqualTo(finalAssinado);
    }

    /**
     * Cliente reenvia o mesmo arquivo no mesmo instante em que a equipe envia o final. Qualquer que seja a
     * ordem, o resultado tem de ser COMPLETO com o PDF final: sem a trava da linha, o commit do cliente
     * podia voltar a situação para ASSINADO_CLIENTE e apagar o final.
     */
    @Test
    void envioDoClienteEDaEquipeAoMesmoTempoNaoDesfazOCompleto() throws Exception {
        byte[] doCliente = PdfAssinadoDeTeste.assinar(gerar());
        mvc.perform(enviarCliente(doCliente)).andExpect(status().isOk());
        byte[] finalAssinado = PdfAssinadoDeTeste.assinar(doCliente);

        for (int rodada = 0; rodada < 30; rodada++) {
            ContratoLocacao antes = contratos.findByPedidoId(pedido.getId()).orElseThrow();
            antes.setSituacao(SituacaoContrato.ASSINADO_CLIENTE);
            antes.setPdfCliente(doCliente);
            antes.setPdfFinal(null);
            antes.setHashFinal(null);
            contratos.save(antes);

            CountDownLatch largada = new CountDownLatch(1);
            CompletableFuture<Integer> cliente = CompletableFuture.supplyAsync(() -> codigoHttp(largada, enviarCliente(doCliente)));
            CompletableFuture<Integer> equipe = CompletableFuture.supplyAsync(
                    () -> codigoHttp(largada, enviarEquipe(finalAssinado, tokenAtendente)));
            largada.countDown();

            assertThat(equipe.get()).isEqualTo(200);
            assertThat(cliente.get()).isIn(200, 400);
            ContratoLocacao depois = contratos.findByPedidoId(pedido.getId()).orElseThrow();
            assertThat(depois.getSituacao()).as("rodada %d", rodada).isEqualTo(SituacaoContrato.COMPLETO);
            assertThat(depois.getHashFinal()).isEqualTo(ContratoService.sha256(finalAssinado));
            assertThat(depois.getPdfFinal()).isEqualTo(finalAssinado);
        }
    }

    private int codigoHttp(CountDownLatch largada, AbstractMockHttpServletRequestBuilder<?> requisicao) {
        try {
            largada.await();
            return mvc.perform(requisicao).andReturn().getResponse().getStatus();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void clienteReenviaEnquantoALocadoraNaoAssinou() throws Exception {
        byte[] gerado = gerar();
        mvc.perform(enviarCliente(PdfAssinadoDeTeste.assinar(gerado))).andExpect(status().isOk());
        byte[] deNovo = PdfAssinadoDeTeste.assinar(gerado);
        mvc.perform(enviarCliente(deNovo)).andExpect(status().isOk());
        assertThat(contratos.findByPedidoId(pedido.getId()).orElseThrow().getHashCliente())
                .isEqualTo(ContratoService.sha256(deNovo));
    }

    @Test
    void pdfRegravadoConferePeloCodigoEFicaMarcado() throws Exception {
        byte[] gerado = gerar();
        byte[] regravado = PdfAssinadoDeTeste.assinar(PdfAssinadoDeTeste.regravar(gerado));
        mvc.perform(enviarCliente(regravado)).andExpect(status().isOk());
        mvc.perform(enviarEquipe(PdfAssinadoDeTeste.assinar(regravado), tokenAtendente)).andExpect(status().isOk());
        assertThat(contratos.findByPedidoId(pedido.getId()).orElseThrow().isConferidoPorCodigo()).isTrue();
    }

    @Test
    void contratoDeOutroPedidoNaoConfere() throws Exception {
        gerar();
        byte[] outro = PdfAssinadoDeTeste.assinar(GeradorContratoPdf.gerar("Outro.", "ZZZZ9999", 999L, null, null));
        mvc.perform(enviarCliente(outro))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(
                    "Este arquivo não é o contrato deste pedido. Baixe o contrato de novo e assine esse arquivo."));
    }

    @Test
    void arquivoQueNaoEPdfOuGrandeDemais() throws Exception {
        gerar();
        mvc.perform(enviarCliente("não é pdf".getBytes(StandardCharsets.UTF_8)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Envie o contrato em PDF"));
        byte[] grande = new byte[10 * 1024 * 1024 + 1];
        System.arraycopy("%PDF-".getBytes(StandardCharsets.US_ASCII), 0, grande, 0, 5);
        mvc.perform(enviarCliente(grande))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O contrato pode ter no máximo 10 MB"));
    }

    @Test
    void equipeSoEnviaDepoisDoCliente() throws Exception {
        byte[] gerado = gerar();
        mvc.perform(enviarEquipe(PdfAssinadoDeTeste.assinarDuasVezes(gerado), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O cliente ainda não enviou o contrato assinado"));
    }

    @Test
    void retiradaSemContratoEhRecusada() throws Exception {
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + pedido.getId() + "/retirada"), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O contrato deste pedido ainda não foi assinado pelas duas partes"));
        // Só a assinatura do cliente ainda não basta
        mvc.perform(enviarCliente(PdfAssinadoDeTeste.assinar(gerar()))).andExpect(status().isOk());
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + pedido.getId() + "/retirada"), tokenAtendente))
            .andExpect(status().isBadRequest());
        assertThat(pedidos.findById(pedido.getId()).orElseThrow().getStatus()).isEqualTo(StatusPedido.APROVADO);
    }

    @Test
    void balcaoLiberaARetirada() throws Exception {
        gerar();
        mvc.perform(comToken(patch(rotaEquipe() + "/balcao"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacaoContrato").value("ASSINADO_BALCAO"));
        ContratoLocacao c = contratos.findByPedidoId(pedido.getId()).orElseThrow();
        assertThat(c.getBalcaoPorId()).isEqualTo(atendente.getId());
        assertThat(c.getBalcaoEm()).isNotNull();
        assertThat(c.getPdfGerado()).isNull();
        assertThat(c.getClienteCpf()).isEqualTo("12345678900");

        mvc.perform(comToken(patch(rotaEquipe() + "/balcao"), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O contrato deste pedido já está completo"));
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + pedido.getId() + "/retirada"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RETIRADO"));
    }

    @Test
    void balcaoSemContratoGeradoCriaALinha() throws Exception {
        mvc.perform(comToken(patch(rotaEquipe() + "/balcao"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacaoContrato").value("ASSINADO_BALCAO"))
            .andExpect(jsonPath("$.codigoContrato").isNotEmpty());
    }

    @Test
    void balcaoSoComPedidoAprovado() throws Exception {
        pedido.setStatus(StatusPedido.EM_ANALISE);
        pedido = pedidos.save(pedido);
        mvc.perform(comToken(patch(rotaEquipe() + "/balcao"), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O contrato só pode ser assinado em pedidos aprovados"));
    }

    @Test
    void locadoraQueNaoExigeContratoRetiraSemContrato() throws Exception {
        locadora.setExigirContrato(false);
        locadoras.save(locadora);
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + pedido.getId() + "/retirada"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RETIRADO"))
            .andExpect(jsonPath("$.situacaoContrato").doesNotExist());
    }

    // ---------- "Exigir contrato" desligado no meio do fluxo ----------

    @Test
    void desligarAExigenciaNoMeioMantemOContratoVisivelEARetiradaApagaOIncompleto() throws Exception {
        mvc.perform(enviarCliente(PdfAssinadoDeTeste.assinar(gerar()))).andExpect(status().isOk());
        locadora.setExigirContrato(false);
        locadoras.save(locadora);

        // O contrato que já existe continua aparecendo para os dois lados
        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenAtendente))
            .andExpect(jsonPath("$.content[0].situacaoContrato").value("ASSINADO_CLIENTE"));
        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenAna))
            .andExpect(jsonPath("$[0].situacaoContrato").value("ASSINADO_CLIENTE"));

        // A trava não vale mais; a retirada apaga o contrato incompleto (PDFs com endereço, CNH e RG)
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + pedido.getId() + "/retirada"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RETIRADO"))
            .andExpect(jsonPath("$.situacaoContrato").doesNotExist());
        assertThat(contratos.findByPedidoId(pedido.getId())).isEmpty();
    }

    @Test
    void desligarAExigenciaDeixaCompletarOContratoQueJaExiste() throws Exception {
        byte[] doCliente = PdfAssinadoDeTeste.assinar(gerar());
        mvc.perform(enviarCliente(doCliente)).andExpect(status().isOk());
        locadora.setExigirContrato(false);
        locadoras.save(locadora);

        mvc.perform(enviarEquipe(PdfAssinadoDeTeste.assinar(doCliente), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacaoContrato").value("COMPLETO"));
        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenAna))
            .andExpect(jsonPath("$[0].situacaoContrato").value("COMPLETO"));
        // O contrato completo fica, mesmo depois da retirada
        mvc.perform(comToken(patch("/api/locadora/pedidos/" + pedido.getId() + "/retirada"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacaoContrato").value("COMPLETO"));
        assertThat(contratos.findByPedidoId(pedido.getId())).isPresent();
    }

    @Test
    void semContratoEComAExigenciaDesligadaEnviarEhRecusado() throws Exception {
        locadora.setExigirContrato(false);
        locadoras.save(locadora);
        mvc.perform(enviarCliente(PdfAssinadoDeTeste.assinar(GeradorContratoPdf.gerar("X.", "ZZZZ9999", 1L, null, null))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Esta locadora não usa contrato pelo site"));
        mvc.perform(enviarEquipe(PdfAssinadoDeTeste.assinarDuasVezes(GeradorContratoPdf.gerar("X.", "ZZZZ9999", 1L, null, null)),
                tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Esta locadora não usa contrato pelo site"));
    }

    // ---------- conferência pelo código: a equipe fica sabendo ----------

    @Test
    void equipeVeQueOArquivoDoClienteSoConferiuPeloCodigo() throws Exception {
        byte[] gerado = gerar();
        byte[] regravado = PdfAssinadoDeTeste.assinar(PdfAssinadoDeTeste.regravar(gerado));
        mvc.perform(enviarCliente(regravado))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.contratoConferidoPorCodigo").value(false));
        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenAtendente))
            .andExpect(jsonPath("$.content[0].contratoConferidoPorCodigo").value(true));
        // Para o cliente o campo vai sempre falso
        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenAna))
            .andExpect(jsonPath("$[0].contratoConferidoPorCodigo").value(false));
        mvc.perform(enviarEquipe(PdfAssinadoDeTeste.assinar(regravado), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.contratoConferidoPorCodigo").value(true));
    }

    @Test
    void conferidoPelosBytesNaoMarcaOCampo() throws Exception {
        mvc.perform(enviarCliente(PdfAssinadoDeTeste.assinar(gerar()))).andExpect(status().isOk());
        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenAtendente))
            .andExpect(jsonPath("$.content[0].contratoConferidoPorCodigo").value(false));
    }

    @Test
    void listaDaEquipeTrazASituacaoDoContrato() throws Exception {
        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenAtendente))
            .andExpect(jsonPath("$.content[0].situacaoContrato").value("AGUARDANDO_CLIENTE"));
        mvc.perform(enviarCliente(PdfAssinadoDeTeste.assinar(gerar()))).andExpect(status().isOk());
        mvc.perform(comToken(get("/api/locadora/pedidos"), tokenAtendente))
            .andExpect(jsonPath("$.content[0].situacaoContrato").value("ASSINADO_CLIENTE"));
        mvc.perform(comToken(get("/api/cliente/pedidos"), tokenAna))
            .andExpect(jsonPath("$[0].situacaoContrato").value("ASSINADO_CLIENTE"));
    }

    @Test
    void outraLocadoraRecebe404() throws Exception {
        byte[] doCliente = PdfAssinadoDeTeste.assinar(gerar());
        mvc.perform(enviarCliente(doCliente)).andExpect(status().isOk());
        mvc.perform(enviarEquipe(PdfAssinadoDeTeste.assinar(doCliente), tokenOutra)).andExpect(status().isNotFound());
        mvc.perform(comToken(get(rotaEquipe() + "?versao=cliente"), tokenOutra)).andExpect(status().isNotFound());
        mvc.perform(comToken(patch(rotaEquipe() + "/balcao"), tokenOutra)).andExpect(status().isNotFound());
        assertThat(contratos.findByPedidoId(pedido.getId()).orElseThrow().getSituacao())
                .isEqualTo(SituacaoContrato.ASSINADO_CLIENTE);
    }

    @Test
    void downloadAntesDeCompletarEhNaoEncontrado() throws Exception {
        gerar();
        mvc.perform(comToken(get(rotaCliente()), tokenAna))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensagem").value("O contrato ainda não está completo"));
    }

    @Test
    void downloadDaEquipeNaoFicaEmCache() throws Exception {
        mvc.perform(enviarCliente(PdfAssinadoDeTeste.assinar(gerar()))).andExpect(status().isOk());
        MvcResult r = mvc.perform(comToken(get(rotaEquipe() + "?versao=cliente"), tokenAtendente))
            .andExpect(status().isOk()).andReturn();
        assertThat(r.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("private").contains("no-store");
        mvc.perform(comToken(get(rotaEquipe() + "?versao=final"), tokenAtendente)).andExpect(status().isNotFound());
        mvc.perform(comToken(get(rotaEquipe() + "?versao=outra"), tokenAtendente)).andExpect(status().isBadRequest());
    }

    @Test
    void clienteSemLoginRecebe401() throws Exception {
        MockMultipartFile arquivo = new MockMultipartFile("arquivo", "c.pdf", "application/pdf", new byte[] {1});
        mvc.perform(multipart(rotaCliente() + "/assinado").file(arquivo)).andExpect(status().isUnauthorized());
        mvc.perform(get(rotaCliente())).andExpect(status().isUnauthorized());
    }

    // ---------- apoio ----------

    private byte[] gerar() throws Exception {
        return mvc.perform(comToken(post(rotaCliente()), tokenAna).contentType(MediaType.APPLICATION_JSON).content(DADOS))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
    }

    private String rotaCliente() {
        return "/api/cliente/pedidos/" + pedido.getId() + "/contrato";
    }

    private String rotaEquipe() {
        return "/api/locadora/pedidos/" + pedido.getId() + "/contrato";
    }

    private AbstractMockHttpServletRequestBuilder<?> enviarCliente(byte[] pdf) {
        return comToken(multipart(rotaCliente() + "/assinado")
                .file(new MockMultipartFile("arquivo", "contrato.pdf", "application/pdf", pdf)), tokenAna);
    }

    private AbstractMockHttpServletRequestBuilder<?> enviarEquipe(byte[] pdf, String token) {
        return comToken(multipart(rotaEquipe() + "/assinado")
                .file(new MockMultipartFile("arquivo", "contrato.pdf", "application/pdf", pdf)), token);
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

    private static Automovel carro(Locadora locadora) {
        Automovel a = new Automovel();
        a.setLocadora(locadora);
        a.setMarca("Chevrolet");
        a.setModelo("Onix");
        a.setAno(2024);
        a.setCor("Branco");
        a.setPlaca("ASS1A23");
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

    private Cliente cliente() {
        Cliente c = new Cliente();
        c.setNome("Ana Souza");
        c.setCpf("12345678900");
        c.setCelular("31988887777");
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(locadora);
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

    private PedidoAluguel pedido(Automovel carro) {
        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(locadora);
        p.setCliente(ana);
        p.setAutomovel(carro);
        p.setRetirada(LocalDateTime.parse("2026-12-12T09:00"));
        p.setDevolucao(LocalDateTime.parse("2026-12-14T09:00"));
        p.setStatus(StatusPedido.APROVADO);
        p.setCriadoEm(LocalDateTime.parse("2026-11-24T10:00"));
        p.setValorDiaria(new BigDecimal("200.00"));
        p.setQuantidadeDiarias(2);
        p.setValorTotal(new BigDecimal("400.00"));
        return p;
    }
}

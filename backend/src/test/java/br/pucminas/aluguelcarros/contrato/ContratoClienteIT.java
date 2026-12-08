package br.pucminas.aluguelcarros.contrato;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.RegraCombustivel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.TokenService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContratoClienteIT {

    private static final String ENDERECO = "Rua das Palmeiras Azuis, 4321, Savassi";
    private static final String CNH = "12345678901";
    private static final String RG = "MG1234567";

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired PedidoRepository pedidos;
    @Autowired ContratoRepository contratos;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired JdbcTemplate jdbc;

    Locadora locadora;
    Automovel carro;
    Cliente ana;
    Cliente bruno;
    PedidoAluguel pedido;
    String tokenAna;
    String tokenBruno;

    @BeforeEach
    void criarDados() {
        locadora = new Locadora();
        locadora.setNome("Contrato A");
        locadora.setSlug("contrato-a");
        locadora.setCnpj("55555555000155");
        locadora.setCorPrincipal("#1A5FD0");
        locadora.setEndereco("Rua Teste, 1");
        locadora.setTelefone("31999990000");
        locadora.setWhatsapp("31999990000");
        locadora.setIntervaloEntreAlugueisDias(2);
        locadora = locadoras.save(locadora);

        carro = new Automovel();
        carro.setLocadora(locadora);
        carro.setMarca("Chevrolet");
        carro.setModelo("Onix");
        carro.setAno(2024);
        carro.setCor("Branco");
        carro.setPlaca("QWE1R23");
        carro.setNumeroFrota(1);
        carro.setCategoria(Categoria.HATCH);
        carro.setCambio(Cambio.MANUAL);
        carro.setLugares(5);
        carro.setMalas(2);
        carro.setValorDiaria(new BigDecimal("1234.56"));
        carro.setAtivo(true);
        carro.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH));
        carro = automoveis.save(carro);

        ana = clientes.save(cliente("Ana Souza", "12345678900"));
        bruno = clientes.save(cliente("Bruno Lima", "98765432100"));
        tokenAna = tokens.gerar(ana);
        tokenBruno = tokens.gerar(bruno);
        pedido = pedidos.save(pedido(StatusPedido.APROVADO));
    }

    @AfterEach
    void apagarDados() {
        contratos.deleteAll(contratos.findAll().stream().filter(c -> c.getLocadoraId().equals(locadora.getId())).toList());
        pedidos.deleteAll(pedidos.findAll().stream().filter(p -> p.getLocadora().getId().equals(locadora.getId())).toList());
        clientes.deleteAll(clientes.findAll().stream().filter(c -> c.getLocadora().getId().equals(locadora.getId())).toList());
        automoveis.deleteAll(automoveis.findAll().stream().filter(a -> a.getLocadora().getId().equals(locadora.getId())).toList());
        locadoras.deleteById(locadora.getId());
    }

    @Test
    void pedidoEmAnaliseRecebe400() throws Exception {
        pedido.setStatus(StatusPedido.EM_ANALISE);
        pedidos.save(pedido);
        mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O contrato só pode ser gerado depois que o pedido for aprovado"));
    }

    @Test
    void pedidoAprovadoGeraPdfComOsDados() throws Exception {
        MvcResult r = mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG))
            .andExpect(status().isOk())
            .andReturn();
        assertThat(r.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(r.getResponse().getHeader("Content-Disposition"))
                .contains("attachment").contains("contrato-pedido-" + pedido.getId() + ".pdf");
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("private").contains("no-store");
        byte[] pdf = r.getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        String texto = texto(pdf);
        assertThat(texto).contains("Ana Souza").contains("QWE1R23").contains("R$ 1.234,56")
                .contains("123.456.789-00").contains("12345678901").contains("Savassi");
        assertThat(texto).contains("Rua das Palmeiras Azuis, 4321");
    }

    // O contrato usa as regras gravadas no pedido, e não as atuais da locadora
    @Test
    void contratoTrazAsRegrasDoPedido() throws Exception {
        pedido.setRegraCombustivel(RegraCombustivel.MESMO_NIVEL);
        pedido.setKmLimiteDia(200);
        pedido.setValorKmExcedente(new BigDecimal("0.80"));
        pedido.setFranquiaSeguro(new BigDecimal("2000.00"));
        pedido.setTaxaAtrasoHora(new BigDecimal("25.00"));
        pedidos.save(pedido);
        locadora.setRegraCombustivel(RegraCombustivel.TANQUE_CHEIO);
        locadora.setTaxaAtrasoHora(new BigDecimal("99.00"));
        locadoras.save(locadora);

        byte[] pdf = mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray();
        String texto = texto(pdf);
        assertThat(texto).contains("Devolva com o mesmo nível de combustível")
                .contains("Até 200 km por dia; acima disso, R$ 0,80 por km")
                .contains("Franquia do seguro: R$ 2.000,00")
                .contains("Atraso: R$ 25,00 por hora")
                .doesNotContain("tanque cheio").doesNotContain("R$ 99,00");
    }

    // 7 diárias de R$ 129,00 com 10%: o papel mostra a conta inteira (subtotal, desconto e total)
    @Test
    void contratoExplicaODesconto() throws Exception {
        pedido.setValorDiaria(new BigDecimal("129.00"));
        pedido.setQuantidadeDiarias(7);
        pedido.setDescontoPct(10);
        pedido.setValorDesconto(new BigDecimal("90.30"));
        pedido.setFaixaDescontoDias(7);
        pedido.setValorTotal(new BigDecimal("812.70"));
        pedidos.save(pedido);

        String texto = texto(mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray()).replaceAll("\\s+", " ");
        assertThat(texto).contains("O valor da diária é de R$ 129,00, o que dá R$ 903,00 pelas 7 diária(s).")
                .contains("Desconto de 10% (7 diárias ou mais): R$ 90,30.")
                .contains("O valor total da locação é de R$ 812,70.");
    }

    // Os adicionais gravados no pedido entram no papel e a conta fecha: subtotal − desconto + adicionais = total
    @Test
    void contratoListaOsAdicionais() throws Exception {
        pedido.setValorDiaria(new BigDecimal("129.00"));
        pedido.setQuantidadeDiarias(7);
        pedido.setDescontoPct(10);
        pedido.setValorDesconto(new BigDecimal("90.30"));
        pedido.setFaixaDescontoDias(7);
        pedido.setValorAdicionais(new BigDecimal("125.00"));
        pedido.setValorTotal(new BigDecimal("937.70"));
        pedido = pedidos.save(pedido);
        String inserir = "insert into pedido_adicionais (pedido_id, nome, valor, cobranca, valor_total) values (?, ?, ?, ?, ?)";
        jdbc.update(inserir, pedido.getId(), "Cadeirinha infantil", new BigDecimal("15.00"), "POR_DIA", new BigDecimal("75.00"));
        jdbc.update(inserir, pedido.getId(), "Motorista extra", new BigDecimal("50.00"), "POR_ALUGUEL", new BigDecimal("50.00"));

        String texto = texto(mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray()).replaceAll("\\s+", " ");
        assertThat(texto).contains("o que dá R$ 903,00 pelas 7 diária(s). Desconto de 10% (7 diárias ou mais): R$ 90,30.")
                .contains("Adicionais: Cadeirinha infantil (R$ 75,00); Motorista extra (R$ 50,00).")
                .contains("O valor total da locação é de R$ 937,70.");
    }

    @Test
    void contratoSemDescontoDizSemDesconto() throws Exception {
        String texto = texto(mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray()).replaceAll("\\s+", " ");
        assertThat(texto).contains("o que dá R$ 2.469,12 pelas 2 diária(s). Sem desconto. Adicionais: nenhum.")
                .contains("O valor total da locação é de R$ 2.469,12.");
    }

    @Test
    void contratoDePedidoAntigoDizQueNaoHaRegra() throws Exception {
        String texto = texto(mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray());
        assertThat(texto).contains("Sem regra de combustível").contains("Quilometragem livre")
                .contains("Sem franquia do seguro").contains("Sem taxa por hora de atraso");
    }

    @Test
    void gerarDuasVezesMantemOCodigo() throws Exception {
        mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG)).andExpect(status().isOk());
        String codigo = contratos.findByPedidoId(pedido.getId()).orElseThrow().getCodigo();
        assertThat(codigo).matches("[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{8}");
        mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO + " 2", CNH, RG)).andExpect(status().isOk());
        ContratoLocacao depois = contratos.findByPedidoId(pedido.getId()).orElseThrow();
        assertThat(depois.getCodigo()).isEqualTo(codigo);
        assertThat(depois.getSituacao()).isEqualTo(SituacaoContrato.AGUARDANDO_CLIENTE);
        assertThat(depois.getHashGerado()).hasSize(64);
    }

    @Test
    void contratoCompletoNaoGeraDeNovo() throws Exception {
        mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG)).andExpect(status().isOk());
        ContratoLocacao c = contratos.findByPedidoId(pedido.getId()).orElseThrow();
        c.setSituacao(SituacaoContrato.COMPLETO);
        contratos.save(c);
        mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O contrato deste pedido já está completo"));
    }

    @Test
    void outroClienteRecebe404() throws Exception {
        mvc.perform(gerar(pedido.getId(), tokenBruno, ENDERECO, CNH, RG)).andExpect(status().isNotFound());
    }

    @Test
    void cnhComDezDigitosRecebe400() throws Exception {
        mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, "1234567890", RG))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O número da CNH tem 11 dígitos"));
    }

    @Test
    void cnhComPontuacaoEhAceita() throws Exception {
        mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, "123.456.789-01", RG)).andExpect(status().isOk());
    }

    @Test
    void enderecoCurtoRecebe400() throws Exception {
        mvc.perform(gerar(pedido.getId(), tokenAna, "Rua A", CNH, RG))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe o endereço completo"));
    }

    @Test
    void enderecoSoDeEspacosRecebe400() throws Exception {
        mvc.perform(gerar(pedido.getId(), tokenAna, " ".repeat(30), CNH, RG))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe o endereço completo"));
    }

    @Test
    void rgVazioRecebe400() throws Exception {
        mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, ""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe o RG"));
    }

    @Test
    void locadoraSemContratoRecebe400() throws Exception {
        locadora.setExigirContrato(false);
        locadoras.save(locadora);
        mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Esta locadora não usa contrato pelo site"));
    }

    @Test
    void dadosPessoaisNaoFicamEmNenhumaColuna() throws Exception {
        mvc.perform(gerar(pedido.getId(), tokenAna, ENDERECO, CNH, RG)).andExpect(status().isOk());
        List<String> colunas = jdbc.queryForList("""
                select column_name from information_schema.columns
                where lower(table_name) = 'contratos_locacao'
                  and (lower(data_type) like '%char%' or lower(data_type) like '%text%')""", String.class);
        assertThat(colunas).isNotEmpty();
        for (String coluna : colunas) {
            List<Map<String, Object>> linhas = jdbc.queryForList(
                    "select " + coluna + " as v from contratos_locacao where " + coluna + " is not null");
            for (Map<String, Object> linha : linhas) {
                String valor = String.valueOf(linha.get("v"));
                assertThat(valor).as(coluna).doesNotContain("Palmeiras").doesNotContain(CNH).doesNotContain(RG);
            }
        }
    }

    private static String texto(byte[] pdf) throws Exception {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(doc).replaceAll("\\s+", " ");
        }
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder gerar(
            Long id, String token, String endereco, String cnh, String rg) {
        return post("/api/cliente/pedidos/" + id + "/contrato")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"endereco\":\"" + endereco + "\",\"cnh\":\"" + cnh + "\",\"rg\":\"" + rg + "\"}");
    }

    private PedidoAluguel pedido(StatusPedido status) {
        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(locadora);
        p.setCliente(ana);
        p.setAutomovel(carro);
        p.setRetirada(LocalDateTime.parse("2026-12-12T09:00"));
        p.setDevolucao(LocalDateTime.parse("2026-12-14T09:00"));
        p.setStatus(status);
        p.setCriadoEm(LocalDateTime.parse("2026-11-24T10:00"));
        p.setValorDiaria(new BigDecimal("1234.56"));
        p.setQuantidadeDiarias(2);
        p.setValorTotal(new BigDecimal("2469.12"));
        return p;
    }

    private Cliente cliente(String nome, String cpf) {
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setCpf(cpf);
        c.setCelular("31988887777");
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(locadora);
        return c;
    }
}

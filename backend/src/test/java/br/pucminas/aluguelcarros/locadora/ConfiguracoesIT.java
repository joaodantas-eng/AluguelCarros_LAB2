package br.pucminas.aluguelcarros.locadora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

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

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import br.pucminas.aluguelcarros.contrato.ModeloContrato;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.model.RegraCombustivel;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Configurações da locadora no design novo: cor da lista, modo de aprovação e regras do aluguel. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ConfiguracoesIT {

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired ObjectMapper json;

    Locadora locadora;
    String tokenDono;
    String tokenAtendente;

    @BeforeEach
    void criarDados() {
        Locadora l = new Locadora();
        l.setNome("Config Teste");
        l.setSlug("config-teste");
        l.setCnpj("77777777000177");
        l.setCorPrincipal("#1A5FD0");
        l.setEndereco("Rua Teste, 1");
        l.setTelefone("31999990000");
        l.setWhatsapp("31999990000");
        locadora = locadoras.save(l);
        tokenDono = tokens.gerar(funcionario("dono@config-teste.com", PapelFuncionario.DONO));
        tokenAtendente = tokens.gerar(funcionario("atendente@config-teste.com", PapelFuncionario.ATENDENTE));
    }

    @AfterEach
    void apagarDados() {
        funcionarios.deleteAll(funcionarios.findAll().stream()
                .filter(f -> f.getLocadora().getId().equals(locadora.getId())).toList());
        locadoras.deleteById(locadora.getId());
    }

    @Test
    void donoSalvaCorDaLista() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono).content(configJson("PETROLEO", "POR_PEDIDO", null)))
            .andExpect(status().isOk());

        mvc.perform(get("/api/l/config-teste"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cor").value("PETROLEO"))
            .andExpect(jsonPath("$.tema.brand").value("#0F5E66"))
            .andExpect(jsonPath("$.corPrincipal").value("#0F5E66"));
    }

    @Test
    void corForaDaListaDa400() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono).content(configJson("ROSA", "POR_PEDIDO", null)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Escolha uma das cores da lista"));
    }

    @Test
    void listaDeCoresTemSeisComContraste() throws Exception {
        String corpo = mvc.perform(comToken(get("/api/locadora/configuracoes/cores"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(6))
            .andReturn().getResponse().getContentAsString();

        JsonNode cores = json.readTree(corpo);
        for (JsonNode cor : cores) {
            String brand = cor.at("/tema/brand").asText();
            assertThat(contraste("#FFFFFF", brand)).as("branco sobre " + cor.get("codigo").asText()).isGreaterThanOrEqualTo(4.5);
            assertThat(contraste(cor.at("/tema/onBrand2").asText(), brand)).as("onBrand2 sobre " + cor.get("codigo").asText()).isGreaterThanOrEqualTo(4.5);
        }
    }

    @Test
    void regrasEmBrancoViramNulo() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono).content(configJson("AZUL", "POR_PEDIDO", "   ")))
            .andExpect(status().isOk());

        mvc.perform(comToken(get("/api/locadora/configuracoes"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.regrasAluguel").value((Object) null));
    }

    @Test
    void modoAprovacaoSalvo() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono).content(configJson("AZUL", "MISTO", "Só maiores de 21 anos.")))
            .andExpect(status().isOk());

        mvc.perform(get("/api/l/config-teste"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.modoAprovacao").value("MISTO"))
            .andExpect(jsonPath("$.regrasAluguel").value("Só maiores de 21 anos."));
    }

    @Test
    void atendenteNaoAlteraConfiguracoes() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenAtendente).content(configJson("AZUL", "MISTO", null)))
            .andExpect(status().isForbidden());
    }

    @Test
    void semLogoLogoUrlNulo() throws Exception {
        mvc.perform(get("/api/l/config-teste"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.logoUrl").value((Object) null));
    }

    @Test
    void donoNaoSalvaModeloComCampoDesconhecido() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, ", \"modeloContrato\":\"Email: {cliente.email}\"")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Campo desconhecido no contrato: {cliente.email}"));
    }

    @Test
    void donoSalvaModeloValidoEOGetDevolveOTexto() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, ", \"modeloContrato\":\"Contrato de {cliente.nome}\"")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.modeloContrato").value("Contrato de {cliente.nome}"))
            .andExpect(jsonPath("$.modeloContratoPadrao").value(false));

        mvc.perform(comToken(get("/api/locadora/configuracoes"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.modeloContrato").value("Contrato de {cliente.nome}"))
            .andExpect(jsonPath("$.modeloContratoPadrao").value(false));
    }

    @Test
    void textoPadraoComCrlfOuEspacoNoFimTambemContaComoPadrao() throws Exception {
        for (String variante : new String[] {
                ModeloContrato.padrao().replace("\n", "\r\n"),
                ModeloContrato.padrao() + "  \n\n",
                ModeloContrato.padrao().replace("\n", "\r\n") + " " }) {
            // Relê a locadora: a versão mudou com a gravação anterior (trava otimista)
            locadora = locadoras.findById(locadora.getId()).orElseThrow();
            locadora.setModeloContrato("Contrato de {cliente.nome}");
            locadoras.save(locadora);

            mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                    .content(configJson("AZUL", "POR_PEDIDO", null, ", \"modeloContrato\":" + json.writeValueAsString(variante))))
                .andExpect(status().isOk());

            assertThat(locadoras.findById(locadora.getId()).orElseThrow().getModeloContrato()).isNull();
        }
    }

    @Test
    void salvarOTextoPadraoVoltaAoPadrao() throws Exception {
        locadora.setModeloContrato("Contrato de {cliente.nome}");
        locadoras.save(locadora);

        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, ", \"modeloContrato\":" + json.writeValueAsString(ModeloContrato.padrao()))))
            .andExpect(status().isOk());

        assertThat(locadoras.findById(locadora.getId()).orElseThrow().getModeloContrato()).isNull();
        mvc.perform(comToken(get("/api/locadora/configuracoes"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.modeloContratoPadrao").value(true))
            .andExpect(jsonPath("$.modeloContrato").value(ModeloContrato.padrao()));
    }

    @Test
    void modeloENuloNaRequisicaoNaoMudaONadaDoQueJaEstaSalvo() throws Exception {
        locadora.setModeloContrato("Contrato de {cliente.nome}");
        locadora.setExigirContrato(false);
        locadoras.save(locadora);

        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono).content(configJson("AZUL", "POR_PEDIDO", null)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.modeloContrato").value("Contrato de {cliente.nome}"))
            .andExpect(jsonPath("$.modeloContratoPadrao").value(false))
            .andExpect(jsonPath("$.exigirContrato").value(false));
    }

    @Test
    void atendenteRecebeOContratoPadrao() throws Exception {
        mvc.perform(comToken(get("/api/locadora/configuracoes/contrato/padrao"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.texto").value(ModeloContrato.padrao()));
    }

    @Test
    void exigirContratoComecaLigadoEPodeSerDesligado() throws Exception {
        mvc.perform(comToken(get("/api/locadora/configuracoes"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.exigirContrato").value(true))
            .andExpect(jsonPath("$.modeloContratoPadrao").value(true))
            .andExpect(jsonPath("$.modeloContrato").value(ModeloContrato.padrao()));

        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, ", \"exigirContrato\":false")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.exigirContrato").value(false));

        mvc.perform(comToken(get("/api/locadora/configuracoes"), tokenDono))
            .andExpect(jsonPath("$.exigirContrato").value(false));
    }

    // ===================== REGRAS DO ALUGUEL =====================

    private static String regras(String combustivel, boolean kmLivre, String limite, String valorKm, String franquia,
            String atraso) {
        return ", \"regras\":{\"combustivel\":\"" + combustivel + "\",\"kmLivre\":" + kmLivre
                + ",\"kmLimiteDia\":" + limite + ",\"valorKmExcedente\":" + valorKm
                + ",\"franquiaSeguro\":" + franquia + ",\"taxaAtrasoHora\":" + atraso + "}";
    }

    @Test
    void regrasComecamNoPadrao() throws Exception {
        mvc.perform(comToken(get("/api/locadora/configuracoes"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.regras.combustivel").value("MESMO_NIVEL"))
            .andExpect(jsonPath("$.regras.kmLivre").value(true))
            .andExpect(jsonPath("$.regras.kmLimiteDia").value((Object) null))
            .andExpect(jsonPath("$.regras.valorKmExcedente").value((Object) null))
            .andExpect(jsonPath("$.regras.franquiaSeguro").value((Object) null))
            .andExpect(jsonPath("$.regras.taxaAtrasoHora").value((Object) null));
    }

    @Test
    void donoSalvaAsRegrasEAVitrineMostra() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, regras("TANQUE_CHEIO", false, "200", "0.80", "2000", "25"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.regras.combustivel").value("TANQUE_CHEIO"))
            .andExpect(jsonPath("$.regras.kmLivre").value(false))
            .andExpect(jsonPath("$.regras.kmLimiteDia").value(200))
            .andExpect(jsonPath("$.regras.valorKmExcedente").value(0.80))
            .andExpect(jsonPath("$.regras.franquiaSeguro").value(2000.00))
            .andExpect(jsonPath("$.regras.taxaAtrasoHora").value(25.00));

        mvc.perform(get("/api/l/config-teste"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.regras.combustivel").value("TANQUE_CHEIO"))
            .andExpect(jsonPath("$.regras.kmLivre").value(false))
            .andExpect(jsonPath("$.regras.kmLimiteDia").value(200))
            .andExpect(jsonPath("$.regras.valorKmExcedente").value(0.80))
            .andExpect(jsonPath("$.regras.franquiaSeguro").value(2000.00))
            .andExpect(jsonPath("$.regras.taxaAtrasoHora").value(25.00));

        Locadora salva = locadoras.findById(locadora.getId()).orElseThrow();
        assertThat(salva.getValorKmExcedente()).isEqualByComparingTo("0.80");
        assertThat(salva.getValorKmExcedente().scale()).isEqualTo(2);
    }

    @Test
    void kmLivreApagaLimiteEValor() throws Exception {
        locadora.setKmLivre(false);
        locadora.setKmLimiteDia(300);
        locadora.setValorKmExcedente(new BigDecimal("1.00"));
        locadoras.save(locadora);

        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, regras("SEM_REGRA", true, "300", "1.00", "null", "null"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.regras.combustivel").value("SEM_REGRA"))
            .andExpect(jsonPath("$.regras.kmLivre").value(true))
            .andExpect(jsonPath("$.regras.kmLimiteDia").value((Object) null))
            .andExpect(jsonPath("$.regras.valorKmExcedente").value((Object) null));
    }

    @Test
    void limiteDeKmFicaEntre50E2000() throws Exception {
        for (String limite : new String[] {"49", "2001", "0", "-10"}) {
            mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                    .content(configJson("AZUL", "POR_PEDIDO", null, regras("MESMO_NIVEL", false, limite, "0.80", "null", "null"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O limite de km por dia deve ficar entre 50 e 2000"));
        }
        for (String limite : new String[] {"50", "2000"}) {
            mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                    .content(configJson("AZUL", "POR_PEDIDO", null, regras("MESMO_NIVEL", false, limite, "0", "null", "null"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regras.kmLimiteDia").value(Integer.parseInt(limite)));
        }
    }

    @Test
    void kmComLimitePedeLimiteEValor() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, regras("MESMO_NIVEL", false, "null", "0.80", "null", "null"))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe o limite de km por dia"));
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, regras("MESMO_NIVEL", false, "200", "null", "null", "null"))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe o valor por km excedente"));
    }

    @Test
    void valoresDasRegrasNaoPodemSerNegativos() throws Exception {
        String[][] casos = {
            {regras("MESMO_NIVEL", false, "200", "-0.01", "null", "null"), "O valor por km excedente não pode ser negativo"},
            {regras("MESMO_NIVEL", true, "null", "null", "-1", "null"), "A franquia do seguro não pode ser negativa"},
            {regras("MESMO_NIVEL", true, "null", "null", "null", "-5"), "A taxa por hora de atraso não pode ser negativa"},
        };
        for (String[] caso : casos) {
            mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono).content(configJson("AZUL", "POR_PEDIDO", null, caso[0])))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(caso[1]));
        }
        // Zero vale
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, regras("MESMO_NIVEL", true, "null", "null", "0", "0"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.regras.franquiaSeguro").value(0))
            .andExpect(jsonPath("$.regras.taxaAtrasoHora").value(0));
    }

    // Mensagem de campo aninhado sai sem o caminho técnico ("regras.franquiaSeguro: ") e diz o limite certo
    @Test
    void valorGrandeDemaisDa400ComMensagemDoTamanho() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, regras("MESMO_NIVEL", true, "null", "null", "123456789", "null"))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A franquia do seguro pode ir até R$ 99.999.999,99, com no máximo 2 casas decimais"));
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, regras("MESMO_NIVEL", true, "null", "null", "null", "1.005"))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A taxa por hora de atraso pode ir até R$ 99.999.999,99, com no máximo 2 casas decimais"));
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, regras("MESMO_NIVEL", false, "200", "123456789", "null", "null"))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("O valor por km excedente pode ir até R$ 99.999.999,99, com no máximo 2 casas decimais"));
    }

    @Test
    void combustivelForaDaListaOuFaltandoDa400() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, ", \"regras\":{\"kmLivre\":true}")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Escolha a regra de combustível"));
    }

    // ===================== CHAVE PIX =====================

    private static String pagamento(String chave) {
        return ", \"pagamento\":{\"chavePix\":" + chave + "}";
    }

    @Test
    void chavePixComecaVaziaEODonoPoeETira() throws Exception {
        mvc.perform(comToken(get("/api/locadora/configuracoes"), tokenDono))
            .andExpect(jsonPath("$.chavePix").value((Object) null));

        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, pagamento("\"  pix@config.com \""))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.chavePix").value("pix@config.com"));

        // Sem o objeto, nada muda
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono).content(configJson("AZUL", "POR_PEDIDO", null)))
            .andExpect(jsonPath("$.chavePix").value("pix@config.com"));

        // Com o objeto, nulo ou vazio tira a chave
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, pagamento("null"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.chavePix").value((Object) null));
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, pagamento("\"x\""))));
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, pagamento("\"   \""))))
            .andExpect(jsonPath("$.chavePix").value((Object) null));
        assertThat(locadoras.findById(locadora.getId()).orElseThrow().getChavePix()).isNull();
    }

    @Test
    void chavePixTemNoMaximo120Caracteres() throws Exception {
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, pagamento("\"" + "a".repeat(121) + "\""))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A chave Pix pode ter no máximo 120 caracteres"));
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, pagamento("\"" + "a".repeat(120) + "\""))))
            .andExpect(status().isOk());
    }

    // ===================== DESCONTO POR PERÍODO =====================

    private static String descontos(String semana, String mes) {
        return ", \"descontos\":{\"descontoSemanaPct\":" + semana + ",\"descontoMesPct\":" + mes + "}";
    }

    @Test
    void descontosComecamVaziosEODonoPoeETira() throws Exception {
        mvc.perform(comToken(get("/api/locadora/configuracoes"), tokenDono))
            .andExpect(jsonPath("$.descontoSemanaPct").value((Object) null))
            .andExpect(jsonPath("$.descontoMesPct").value((Object) null));

        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, descontos("10", "20"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.descontoSemanaPct").value(10))
            .andExpect(jsonPath("$.descontoMesPct").value(20));

        // Sem o objeto, nada muda
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono).content(configJson("AZUL", "POR_PEDIDO", null)))
            .andExpect(jsonPath("$.descontoSemanaPct").value(10))
            .andExpect(jsonPath("$.descontoMesPct").value(20));

        // Com o objeto, nulo tira o desconto; zero também vira "sem desconto"
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, descontos("null", "0"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.descontoSemanaPct").value((Object) null))
            .andExpect(jsonPath("$.descontoMesPct").value((Object) null));
        Locadora salva = locadoras.findById(locadora.getId()).orElseThrow();
        assertThat(salva.getDescontoSemanaPct()).isNull();
        assertThat(salva.getDescontoMesPct()).isNull();
    }

    @Test
    void descontoFicaEntre0E50() throws Exception {
        String[][] casos = {
            {descontos("51", "null"), "O desconto deve ficar entre 0 e 50%"},
            {descontos("-1", "null"), "O desconto deve ficar entre 0 e 50%"},
            {descontos("null", "51"), "O desconto deve ficar entre 0 e 50%"},
        };
        for (String[] caso : casos) {
            mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono).content(configJson("AZUL", "POR_PEDIDO", null, caso[0])))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(caso[1]));
        }
        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono)
                .content(configJson("AZUL", "POR_PEDIDO", null, descontos("50", "50"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.descontoSemanaPct").value(50))
            .andExpect(jsonPath("$.descontoMesPct").value(50));
    }

    @Test
    void regrasNulasNaRequisicaoNaoMudamNada() throws Exception {
        locadora.setRegraCombustivel(RegraCombustivel.TANQUE_CHEIO);
        locadora.setKmLivre(false);
        locadora.setKmLimiteDia(300);
        locadora.setValorKmExcedente(new BigDecimal("1.00"));
        locadora.setFranquiaSeguro(new BigDecimal("900.00"));
        locadoras.save(locadora);

        mvc.perform(comToken(put("/api/locadora/configuracoes"), tokenDono).content(configJson("AZUL", "POR_PEDIDO", null)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.regras.combustivel").value("TANQUE_CHEIO"))
            .andExpect(jsonPath("$.regras.kmLimiteDia").value(300))
            .andExpect(jsonPath("$.regras.franquiaSeguro").value(900.00));
    }

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private static String configJson(String cor, String modo, String regras) {
        return configJson(cor, modo, regras, "");
    }

    // extra: campos a mais no JSON, já com a vírgula na frente
    private static String configJson(String cor, String modo, String regras, String extra) {
        return "{\"nome\":\"Config Teste\",\"cor\":\"" + cor + "\",\"modoAprovacao\":\"" + modo + "\","
                + "\"regrasAluguel\":" + (regras == null ? "null" : "\"" + regras + "\"") + ","
                + "\"endereco\":\"Rua Nova, 10\",\"telefone\":\"3133334444\",\"whatsapp\":\"31988887777\","
                + "\"intervaloEntreAlugueisDias\":1" + extra + "}";
    }

    // Contraste WCAG entre duas cores #RRGGBB
    private static double contraste(String a, String b) {
        double la = luminancia(a);
        double lb = luminancia(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminancia(String hex) {
        double[] c = new double[3];
        for (int i = 0; i < 3; i++) {
            double v = Integer.parseInt(hex.substring(1 + 2 * i, 3 + 2 * i), 16) / 255.0;
            c[i] = v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }

    private Funcionario funcionario(String email, PapelFuncionario papel) {
        Funcionario f = new Funcionario();
        f.setNome(papel.name());
        f.setEmail(email);
        f.setPapel(papel);
        f.setSenha(encoder.encode("segredo123"));
        f.setLocadora(locadora);
        return funcionarios.save(f);
    }
}

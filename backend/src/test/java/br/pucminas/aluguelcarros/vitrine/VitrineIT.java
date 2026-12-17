package br.pucminas.aluguelcarros.vitrine;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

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
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.midia.FotoAutomovel;
import br.pucminas.aluguelcarros.midia.FotoAutomovelRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.LimiteDeTentativas;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTeste;
import br.pucminas.aluguelcarros.seguranca.RelogioConfig;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTesteConfig;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
@Transactional
class VitrineIT {

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired PedidoRepository pedidos;
    @Autowired FotoAutomovelRepository fotos;
    @Autowired PasswordEncoder encoder;
    @Autowired RelogioDeTeste relogio;
    @Autowired LimiteDeTentativas limite;

    Locadora locadoraA;
    Locadora locadoraB;
    Automovel onix;

    @AfterEach
    void relogioNormal() {
        relogio.voltarAoNormal();
        limite.limpar();
    }

    @BeforeEach
    void criarDados() {
        // As datas dos testes são fixas (dezembro de 2026): o "agora" também fica fixo, antes delas
        relogio.parar(LocalDateTime.of(2026, 12, 10, 12, 0).atZone(RelogioConfig.FUSO).toInstant());
        limite.limpar();
        locadoraA = locadoras.save(locadora("Locadora A", "locadora-a", "11111111000111"));
        locadoraB = locadoras.save(locadora("Locadora B", "locadora-b", "22222222000122"));
        onix = automoveis.save(carro(locadoraA, 1, "Chevrolet", "Onix", Categoria.HATCH, "219.00", true, "AAA1A11"));
    }

    @Test
    void slugInexistenteOuInativoDa404() throws Exception {
        mvc.perform(get("/api/l/nao-existe")).andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensagem").isNotEmpty());
        mvc.perform(get("/api/l/nao-existe/automoveis")).andExpect(status().isNotFound());

        locadoraA.setAtiva(false);
        locadoras.saveAndFlush(locadoraA);

        mvc.perform(get("/api/l/locadora-a")).andExpect(status().isNotFound());
        mvc.perform(get("/api/l/locadora-a/automoveis")).andExpect(status().isNotFound());
    }

    @Test
    void mostraDadosPublicosDaLocadora() throws Exception {
        mvc.perform(get("/api/l/locadora-a"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Locadora A"))
            .andExpect(jsonPath("$.slug").value("locadora-a"))
            .andExpect(jsonPath("$.corPrincipal").value("#1A5FD0"))
            .andExpect(jsonPath("$.whatsapp").value("31999990000"))
            .andExpect(jsonPath("$.intervaloEntreAlugueisDias").value(2))
            .andExpect(jsonPath("$.cnpj").doesNotExist());
    }

    @Test
    void listaSoCarrosAtivosDaLocadora() throws Exception {
        automoveis.save(carro(locadoraA, 2, "Fiat", "Argo", Categoria.HATCH, "200.00", false, "BBB2B22"));
        automoveis.save(carro(locadoraB, 1, "VW", "Polo", Categoria.HATCH, "250.00", true, "CCC3C33"));

        mvc.perform(get("/api/l/locadora-a/automoveis"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].modelo").value("Onix"))
            .andExpect(jsonPath("$[0].quantidadeDiarias").doesNotExist())
            .andExpect(jsonPath("$[0].livre").doesNotExist())
            .andExpect(jsonPath("$[0].placa").doesNotExist());
    }

    @Test
    void ordenaPorDiariaEFiltraPorCategoriaEBusca() throws Exception {
        automoveis.save(carro(locadoraA, 2, "Fiat", "Argo", Categoria.HATCH, "150.00", true, "BBB2B22"));
        automoveis.save(carro(locadoraA, 3, "Jeep", "Renegade", Categoria.SUV, "300.00", true, "CCC3C33"));

        mvc.perform(get("/api/l/locadora-a/automoveis"))
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].modelo").value("Argo"))
            .andExpect(jsonPath("$[2].modelo").value("Renegade"));
        mvc.perform(get("/api/l/locadora-a/automoveis").param("categoria", "SUV"))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].modelo").value("Renegade"));
        mvc.perform(get("/api/l/locadora-a/automoveis").param("busca", "jEEp"))
            .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/l/locadora-a/automoveis").param("busca", "NIX"))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].modelo").value("Onix"));
    }

    @Test
    void calculaTotalParaAsDatas() throws Exception {
        mvc.perform(get("/api/l/locadora-a/automoveis")
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-14T09:00"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].quantidadeDiarias").value(2))
            .andExpect(jsonPath("$[0].valorTotal").value(438.00))
            .andExpect(jsonPath("$[0].livre").value(true))
            .andExpect(jsonPath("$[0].livreAPartirDe").doesNotExist());
    }

    @Test
    void semDescontoConfiguradoODescontoVemZerado() throws Exception {
        mvc.perform(get("/api/l/locadora-a/automoveis")
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-19T09:00"))
            .andExpect(jsonPath("$[0].quantidadeDiarias").value(7))
            .andExpect(jsonPath("$[0].descontoPct").value(0))
            .andExpect(jsonPath("$[0].valorDesconto").value(0))
            .andExpect(jsonPath("$[0].valorTotal").value(1533.00));
        // Sem datas, não há desconto nem total
        mvc.perform(get("/api/l/locadora-a/automoveis"))
            .andExpect(jsonPath("$[0].descontoPct").value((Object) null))
            .andExpect(jsonPath("$[0].valorDesconto").value((Object) null));
    }

    @Test
    void descontoDaSemanaNaListaENoDetalhe() throws Exception {
        locadoraA.setDescontoSemanaPct(10);
        locadoraA.setDescontoMesPct(20);
        locadoras.save(locadoraA);

        // 6 diárias: sem desconto
        mvc.perform(get("/api/l/locadora-a/automoveis")
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-18T09:00"))
            .andExpect(jsonPath("$[0].descontoPct").value(0))
            .andExpect(jsonPath("$[0].valorTotal").value(1314.00));
        // 7 diárias × 219 = 1533,00; 10% = 153,30
        mvc.perform(get("/api/l/locadora-a/automoveis")
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-19T09:00"))
            .andExpect(jsonPath("$[0].descontoPct").value(10))
            .andExpect(jsonPath("$[0].valorDesconto").value(153.30))
            .andExpect(jsonPath("$[0].faixaDescontoDias").value(7))
            .andExpect(jsonPath("$[0].valorTotal").value(1379.70));
        mvc.perform(get("/api/l/locadora-a/automoveis/" + onix.getId())
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-19T09:00"))
            .andExpect(jsonPath("$.descontoPct").value(10))
            .andExpect(jsonPath("$.valorDesconto").value(153.30))
            .andExpect(jsonPath("$.valorTotal").value(1379.70));
        // 30 diárias × 219 = 6570,00; 20% = 1314,00
        mvc.perform(get("/api/l/locadora-a/automoveis/" + onix.getId())
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2027-01-11T09:00"))
            .andExpect(jsonPath("$.quantidadeDiarias").value(30))
            .andExpect(jsonPath("$.descontoPct").value(20))
            .andExpect(jsonPath("$.valorDesconto").value(1314.00))
            .andExpect(jsonPath("$.faixaDescontoDias").value(30))
            .andExpect(jsonPath("$.valorTotal").value(5256.00));
    }

    @Test
    void apenasUmaDasDatasDa400() throws Exception {
        mvc.perform(get("/api/l/locadora-a/automoveis").param("retirada", "2026-12-12T09:00"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe a retirada e a devolução"));
    }

    @Test
    void devolucaoAntesDaRetiradaDa400() throws Exception {
        mvc.perform(get("/api/l/locadora-a/automoveis")
                .param("retirada", "2026-12-14T09:00").param("devolucao", "2026-12-12T09:00"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A devolução precisa ser depois da retirada"));
    }

    @Test
    void carroOcupadoMostraLivreAPartirDe() throws Exception {
        pedido(onix, StatusPedido.APROVADO, "2026-12-13T09:00", "2026-12-15T09:00");

        mvc.perform(get("/api/l/locadora-a/automoveis")
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-14T09:00"))
            .andExpect(jsonPath("$[0].livre").value(false))
            .andExpect(jsonPath("$[0].livreAPartirDe").value("2026-12-17"));
    }

    @Test
    void pedidoReprovadoOuCanceladoNaoOcupa() throws Exception {
        pedido(onix, StatusPedido.REPROVADO, "2026-12-13T09:00", "2026-12-15T09:00");
        pedido(onix, StatusPedido.CANCELADO, "2026-12-13T09:00", "2026-12-15T09:00");

        mvc.perform(get("/api/l/locadora-a/automoveis")
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-14T09:00"))
            .andExpect(jsonPath("$[0].livre").value(true));
    }

    @Test
    void carroRetiradoNaoTemPrevisaoDeLiberacao() throws Exception {
        pedido(onix, StatusPedido.RETIRADO, "2026-12-13T09:00", "2026-12-15T09:00");

        mvc.perform(get("/api/l/locadora-a/automoveis")
                .param("retirada", "2026-12-20T09:00").param("devolucao", "2026-12-22T09:00"))
            .andExpect(jsonPath("$[0].livre").value(false))
            .andExpect(jsonPath("$[0].livreAPartirDe").doesNotExist());
    }

    @Test
    void detalheNaoExpoePlaca() throws Exception {
        mvc.perform(get("/api/l/locadora-a/automoveis/" + onix.getId())
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-14T09:00"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.placa").doesNotExist())
            .andExpect(jsonPath("$.documentosExigidos[0]").value("CNH"))
            .andExpect(jsonPath("$.documentosExigidos[1]").value("COMPROVANTE_RESIDENCIA"))
            .andExpect(jsonPath("$.observacaoDocumentos").value("caução de R$ 500"))
            .andExpect(jsonPath("$.valorTotal").value(438.00))
            .andExpect(jsonPath("$.livre").value(true));
    }

    @Test
    void detalheDeCarroInativoOuDeOutraLocadoraDa404() throws Exception {
        Automovel inativo = automoveis.save(carro(locadoraA, 2, "Fiat", "Argo", Categoria.HATCH, "200.00", false, "BBB2B22"));
        Automovel deB = automoveis.save(carro(locadoraB, 1, "VW", "Polo", Categoria.HATCH, "250.00", true, "CCC3C33"));

        mvc.perform(get("/api/l/locadora-a/automoveis/" + inativo.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/api/l/locadora-a/automoveis/" + deB.getId())).andExpect(status().isNotFound());
    }

    private static final String DATAS = "retirada=2026-12-12T09:00&devolucao=2026-12-14T09:00";

    @Test
    void resumoContaLivresPorCategoria() throws Exception {
        automoveis.delete(onix);
        automoveis.flush();
        automoveis.save(carro(locadoraA, 2, "Chevrolet", "Onix", Categoria.HATCH, "129.00", true, "BBB2B22"));
        automoveis.save(carro(locadoraA, 3, "Fiat", "Argo", Categoria.HATCH, "149.00", true, "CCC3C33"));
        Automovel ocupado = automoveis.save(carro(locadoraA, 4, "Fiat", "Mobi", Categoria.HATCH, "99.00", true, "DDD4D44"));
        automoveis.save(carro(locadoraA, 5, "Jeep", "Renegade", Categoria.SUV, "300.00", true, "EEE5E55"));
        automoveis.save(carro(locadoraB, 1, "VW", "Polo", Categoria.SEDA, "50.00", true, "FFF6F66"));
        pedido(ocupado, StatusPedido.APROVADO, "2026-12-13T09:00", "2026-12-15T09:00");

        mvc.perform(get("/api/l/locadora-a/resumo?" + DATAS))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.categorias.length()").value(3))
            .andExpect(jsonPath("$.categorias[0].categoria").value("HATCH"))
            .andExpect(jsonPath("$.categorias[0].livres").value(2))
            .andExpect(jsonPath("$.categorias[0].desdeDiaria").value(129.00))
            .andExpect(jsonPath("$.categorias[1].categoria").value("SEDA"))
            .andExpect(jsonPath("$.categorias[1].livres").value(0))
            .andExpect(jsonPath("$.categorias[1].desdeDiaria").doesNotExist())
            .andExpect(jsonPath("$.categorias[2].categoria").value("SUV"))
            .andExpect(jsonPath("$.categorias[2].livres").value(1))
            .andExpect(jsonPath("$.todos.categoria").doesNotExist())
            .andExpect(jsonPath("$.todos.livres").value(3))
            .andExpect(jsonPath("$.todos.desdeDiaria").value(129.00));
    }

    @Test
    void resumoSemDatasDa400() throws Exception {
        mvc.perform(get("/api/l/locadora-a/resumo"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe a retirada e a devolução"));
        mvc.perform(get("/api/l/locadora-a/resumo?retirada=2026-12-12T09:00"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Informe a retirada e a devolução"));
    }

    @Test
    void maisAlugadosPorQuantidadeDePedidos() throws Exception {
        automoveis.delete(onix);
        automoveis.flush();
        Automovel a = automoveis.save(carro(locadoraA, 1, "Fiat", "A", Categoria.HATCH, "300.00", true, "AAA1A11"));
        Automovel b = automoveis.save(carro(locadoraA, 2, "Fiat", "B", Categoria.HATCH, "100.00", true, "BBB2B22"));
        automoveis.save(carro(locadoraA, 3, "Fiat", "C", Categoria.HATCH, "50.00", true, "CCC3C33"));
        Automovel d = automoveis.save(carro(locadoraA, 4, "Fiat", "D", Categoria.HATCH, "200.00", true, "DDD4D44"));
        for (int i = 0; i < 3; i++) {
            pedido(a, StatusPedido.REPROVADO, "2026-10-0" + (i + 1) + "T09:00", "2026-10-0" + (i + 1) + "T18:00");
        }
        pedido(b, StatusPedido.EM_ANALISE, "2026-10-01T09:00", "2026-10-02T09:00");
        pedido(d, StatusPedido.CANCELADO, "2026-10-01T09:00", "2026-10-02T09:00");
        pedido(d, StatusPedido.APROVADO, "2026-12-13T09:00", "2026-12-15T09:00");

        mvc.perform(get("/api/l/locadora-a/resumo?" + DATAS))
            .andExpect(jsonPath("$.maisAlugados.length()").value(3))
            .andExpect(jsonPath("$.maisAlugados[0].id").value(a.getId()))
            .andExpect(jsonPath("$.maisAlugados[1].id").value(d.getId()))
            .andExpect(jsonPath("$.maisAlugados[1].livre").value(false))
            .andExpect(jsonPath("$.maisAlugados[2].id").value(b.getId()))
            .andExpect(jsonPath("$.maisAlugados[0].livre").value(true));
    }

    @Test
    void maisAlugadosSemPedidosUsaMenorDiaria() throws Exception {
        automoveis.delete(onix);
        automoveis.flush();
        automoveis.save(carro(locadoraA, 1, "Fiat", "Caro", Categoria.SUV, "300.00", true, "AAA1A11"));
        automoveis.save(carro(locadoraA, 2, "Fiat", "Medio", Categoria.HATCH, "150.00", true, "BBB2B22"));
        automoveis.save(carro(locadoraA, 3, "Fiat", "Barato", Categoria.HATCH, "90.00", true, "CCC3C33"));
        automoveis.save(carro(locadoraA, 4, "Fiat", "Normal", Categoria.HATCH, "120.00", true, "DDD4D44"));
        automoveis.save(carro(locadoraA, 5, "Fiat", "Desativado", Categoria.HATCH, "10.00", false, "EEE5E55"));

        mvc.perform(get("/api/l/locadora-a/resumo?" + DATAS))
            .andExpect(jsonPath("$.maisAlugados.length()").value(3))
            .andExpect(jsonPath("$.maisAlugados[0].modelo").value("Barato"))
            .andExpect(jsonPath("$.maisAlugados[1].modelo").value("Normal"))
            .andExpect(jsonPath("$.maisAlugados[2].modelo").value("Medio"));
    }

    @Test
    void maisAlugadosIgnoraCarroDesativadoMesmoComPedidos() throws Exception {
        Automovel velho = automoveis.save(carro(locadoraA, 2, "Fiat", "Velho", Categoria.HATCH, "80.00", false, "BBB2B22"));
        pedido(velho, StatusPedido.REPROVADO, "2026-10-01T09:00", "2026-10-02T09:00");

        mvc.perform(get("/api/l/locadora-a/resumo?" + DATAS))
            .andExpect(jsonPath("$.maisAlugados.length()").value(1))
            .andExpect(jsonPath("$.maisAlugados[0].id").value(onix.getId()));
    }

    @Test
    void filtroDeCambio() throws Exception {
        Automovel auto = carro(locadoraA, 2, "Fiat", "Argo", Categoria.HATCH, "150.00", true, "BBB2B22");
        auto.setCambio(Cambio.AUTOMATICO);
        automoveis.save(auto);

        mvc.perform(get("/api/l/locadora-a/automoveis").param("cambio", "AUTOMATICO"))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].modelo").value("Argo"))
            .andExpect(jsonPath("$[0].cambio").value("AUTOMATICO"));
        mvc.perform(get("/api/l/locadora-a/automoveis").param("cambio", "MANUAL"))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].modelo").value("Onix"));
    }

    @Test
    void detalheTrazFotosCaucaoEItens() throws Exception {
        onix.setCaucao(new BigDecimal("500.00"));
        onix.setItensIncluidos(new java.util.ArrayList<>(List.of("Km livre", "Seguro", "Cadeirinha")));
        onix.setArCondicionado(true);
        onix.setCombustivel("Flex");
        onix.setAprovacaoPropria(true);
        automoveis.saveAndFlush(onix);
        FotoAutomovel f1 = fotos.save(new FotoAutomovel(onix, 0, "image/png", new byte[] {1}, LocalDateTime.parse("2026-11-24T10:00")));
        FotoAutomovel f2 = fotos.save(new FotoAutomovel(onix, 1, "image/png", new byte[] {2}, LocalDateTime.parse("2026-11-24T10:00")));

        mvc.perform(get("/api/l/locadora-a/automoveis/" + onix.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fotos.length()").value(2))
            .andExpect(jsonPath("$.fotos[0]").value("/api/l/locadora-a/fotos/" + f1.getId()))
            .andExpect(jsonPath("$.fotos[1]").value("/api/l/locadora-a/fotos/" + f2.getId()))
            .andExpect(jsonPath("$.caucao").value(500.00))
            .andExpect(jsonPath("$.itensIncluidos[0]").value("Km livre"))
            .andExpect(jsonPath("$.itensIncluidos[2]").value("Cadeirinha"))
            .andExpect(jsonPath("$.arCondicionado").value(true))
            .andExpect(jsonPath("$.combustivel").value("Flex"))
            .andExpect(jsonPath("$.aprovacaoPropria").value(true));
    }

    @Test
    void listaTrazCapaEDadosNovos() throws Exception {
        onix.setArCondicionado(true);
        onix.setCombustivel("Flex");
        automoveis.saveAndFlush(onix);
        FotoAutomovel f1 = fotos.save(new FotoAutomovel(onix, 0, "image/png", new byte[] {1}, LocalDateTime.parse("2026-11-24T10:00")));
        fotos.save(new FotoAutomovel(onix, 1, "image/png", new byte[] {2}, LocalDateTime.parse("2026-11-24T10:00")));
        automoveis.save(carro(locadoraA, 2, "Fiat", "Argo", Categoria.HATCH, "300.00", true, "BBB2B22"));

        mvc.perform(get("/api/l/locadora-a/automoveis"))
            .andExpect(jsonPath("$[0].capaUrl").value("/api/l/locadora-a/fotos/" + f1.getId()))
            .andExpect(jsonPath("$[0].arCondicionado").value(true))
            .andExpect(jsonPath("$[0].combustivel").value("Flex"))
            .andExpect(jsonPath("$[1].capaUrl").doesNotExist());
    }

    @Test
    void listaUsaNomeSimplificado() throws Exception {
        Automovel cru = automoveis.save(carro(locadoraA, 2, "GM - Chevrolet", "ONIX HATCH 1.0 12V Flex 5p Mec.",
                Categoria.HATCH, "100.00", true, "BBB2B22"));

        mvc.perform(get("/api/l/locadora-a/automoveis"))
            .andExpect(jsonPath("$[0].marca").value("Chevrolet"))
            .andExpect(jsonPath("$[0].modelo").value("Onix"));
        mvc.perform(get("/api/l/locadora-a/automoveis/" + cru.getId()))
            .andExpect(jsonPath("$.marca").value("Chevrolet"))
            .andExpect(jsonPath("$.modelo").value("Onix"));
    }

    @Test
    void cadastroCriaClienteEJaEntraLogado() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "529.982.247-25", "(31) 98888-7777", "segredo123")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.nome").value("Ana"))
            .andExpect(jsonPath("$.perfil").value("CLIENTE"))
            .andExpect(jsonPath("$.slug").value("locadora-a"));
    }

    @Test
    void cadastroComCpfFormatadoSalvaSoDigitos() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "529.982.247-25", "(31) 98888-7777", "segredo123")))
            .andExpect(status().isCreated());

        Cliente salvo = clientes.findByLocadoraIdAndCpf(locadoraA.getId(), "52998224725").orElseThrow();
        org.assertj.core.api.Assertions.assertThat(salvo.getCelular()).isEqualTo("31988887777");
        org.assertj.core.api.Assertions.assertThat(encoder.matches("segredo123", salvo.getSenha())).isTrue();
    }

    @Test
    void cadastroComCpfRepetidoNaMesmaLocadoraRecusa() throws Exception {
        String corpo = cadastro("Ana", "52998224725", "31988887777", "segredo123");
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isCreated());

        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Outra", "529.982.247-25", "31977776666", "segredo123")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Já existe uma conta com este CPF"));
    }

    @Test
    void senhaMuitoLongaRecusaSem500() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "52998224725", "31988887777", "a".repeat(80))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").exists());
    }

    @Test
    void celularForaDoTamanhoRecusa() throws Exception {
        for (String celular : new String[] {"3198888", "3198888777712"}) {
            mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                    .content(cadastro("Ana", "52998224725", celular, "segredo123")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Celular deve ter DDD e número (10 ou 11 dígitos)"));
        }
    }

    @Test
    void categoriaInvalidaDa400ComMensagem() throws Exception {
        mvc.perform(get("/api/l/locadora-a/automoveis?categoria=XYZ"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Valor inválido para o campo categoria"));
    }

    @Test
    void mesmoCpfEmOutraLocadoraPermite() throws Exception {
        String corpo = cadastro("Ana", "52998224725", "31988887777", "segredo123");
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/l/locadora-b/clientes").contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isCreated());
    }

    @Test
    void senhaCurtaRecusa() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "52998224725", "31988887777", "12345")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha precisa ter pelo menos 6 caracteres"));
    }

    @Test
    void cadastroSemCelularOuComCpfInvalidoRecusa() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "52998224725", "", "segredo123")))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "123", "31988887777", "segredo123")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Confira o CPF: os números não formam um CPF válido."));
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "52998224724", "31988887777", "segredo123")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Confira o CPF: os números não formam um CPF válido."));
    }

    @Test
    void cadastroEmLocadoraInativaDa404() throws Exception {
        locadoraB.setAtiva(false);
        locadoras.saveAndFlush(locadoraB);

        mvc.perform(post("/api/l/locadora-b/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "52998224725", "31988887777", "segredo123")))
            .andExpect(status().isNotFound());
    }

    @Test
    void sextoCadastroDoMesmoIpEmUmaHoraRecebe429() throws Exception {
        String[] cpfs = {"52998224725", "11144477735", "39053344705", "12345678909", "10000000108", "20000000299"};
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                    .content(cadastro("Ana " + i, cpfs[i], "31988887777", "segredo123")))
                .andExpect(status().isCreated());
        }
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana 5", cpfs[5], "31988887777", "segredo123")))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.mensagem").value(
                "Muitos cadastros feitos daqui em pouco tempo. Tente de novo daqui a uma hora."));

        // A janela é deslizante: passada uma hora, o IP cadastra de novo
        relogio.parar(LocalDateTime.of(2026, 12, 10, 13, 1).atZone(RelogioConfig.FUSO).toInstant());
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana 5", cpfs[5], "31988887777", "segredo123")))
            .andExpect(status().isCreated());
    }

    @Test
    void cadastroComCpfRepetidoNaoGastaOLimiteDoIp() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "52998224725", "31988887777", "segredo123")))
            .andExpect(status().isCreated());
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                    .content(cadastro("Ana", "52998224725", "31988887777", "segredo123")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Já existe uma conta com este CPF"));
        }
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Bia", "11144477735", "31988887777", "segredo123")))
            .andExpect(status().isCreated());
    }

    @Test
    void cadastroComCpfInvalidoNaoGastaOLimiteDoIp() throws Exception {
        for (int i = 0; i < 6; i++) {
            mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                    .content(cadastro("Ana", "52998224724", "31988887777", "segredo123")))
                .andExpect(status().isBadRequest());
        }
    }

    private void pedido(Automovel automovel, StatusPedido status, String retirada, String devolucao) {
        Cliente c = new Cliente();
        c.setNome("Cliente " + System.nanoTime());
        c.setCpf(String.valueOf(10000000000L + (System.nanoTime() % 80000000000L)));
        c.setCelular("31988887777");
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(automovel.getLocadora());
        c = clientes.save(c);

        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(automovel.getLocadora());
        p.setCliente(c);
        p.setAutomovel(automovel);
        p.setRetirada(LocalDateTime.parse(retirada));
        p.setDevolucao(LocalDateTime.parse(devolucao));
        p.setStatus(status);
        p.setCriadoEm(LocalDateTime.parse("2026-11-24T10:00"));
        p.setValorDiaria(automovel.getValorDiaria());
        p.setQuantidadeDiarias(2);
        p.setValorTotal(automovel.getValorDiaria().multiply(BigDecimal.TWO));
        pedidos.save(p);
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

    private static Automovel carro(Locadora locadora, int frota, String marca, String modelo, Categoria categoria,
            String diaria, boolean ativo, String placa) {
        Automovel a = new Automovel();
        a.setLocadora(locadora);
        a.setMarca(marca);
        a.setModelo(modelo);
        a.setAno(2024);
        a.setCor("Branco");
        a.setPlaca(placa);
        a.setNumeroFrota(frota);
        a.setCategoria(categoria);
        a.setCambio(Cambio.MANUAL);
        a.setLugares(5);
        a.setMalas(2);
        a.setValorDiaria(new BigDecimal(diaria));
        a.setAtivo(ativo);
        a.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH, DocumentoExigido.COMPROVANTE_RESIDENCIA));
        a.setObservacaoDocumentos("caução de R$ 500");
        return a;
    }

    private static String cadastro(String nome, String cpf, String celular, String senha) {
        return "{\"nome\":\"" + nome + "\",\"cpf\":\"" + cpf + "\",\"celular\":\"" + celular
                + "\",\"senha\":\"" + senha + "\"}";
    }
}

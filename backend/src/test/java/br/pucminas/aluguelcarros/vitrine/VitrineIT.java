package br.pucminas.aluguelcarros.vitrine;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumSet;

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
import br.pucminas.aluguelcarros.repository.PedidoRepository;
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
    @Autowired PasswordEncoder encoder;

    Locadora locadoraA;
    Locadora locadoraB;
    Automovel onix;

    @BeforeEach
    void criarDados() {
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

    @Test
    void cadastroCriaClienteEJaEntraLogado() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "123.456.789-00", "(31) 98888-7777", "segredo123")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.nome").value("Ana"))
            .andExpect(jsonPath("$.perfil").value("CLIENTE"))
            .andExpect(jsonPath("$.slug").value("locadora-a"));
    }

    @Test
    void cadastroComCpfFormatadoSalvaSoDigitos() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "123.456.789-00", "(31) 98888-7777", "segredo123")))
            .andExpect(status().isCreated());

        Cliente salvo = clientes.findByLocadoraIdAndCpf(locadoraA.getId(), "12345678900").orElseThrow();
        org.assertj.core.api.Assertions.assertThat(salvo.getCelular()).isEqualTo("31988887777");
        org.assertj.core.api.Assertions.assertThat(encoder.matches("segredo123", salvo.getSenha())).isTrue();
    }

    @Test
    void cadastroComCpfRepetidoNaMesmaLocadoraRecusa() throws Exception {
        String corpo = cadastro("Ana", "12345678900", "31988887777", "segredo123");
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isCreated());

        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Outra", "123.456.789-00", "31977776666", "segredo123")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Já existe uma conta com este CPF"));
    }

    @Test
    void senhaMuitoLongaRecusaSem500() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "12345678900", "31988887777", "a".repeat(80))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").exists());
    }

    @Test
    void celularForaDoTamanhoRecusa() throws Exception {
        for (String celular : new String[] {"3198888", "3198888777712"}) {
            mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                    .content(cadastro("Ana", "12345678900", celular, "segredo123")))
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
        String corpo = cadastro("Ana", "12345678900", "31988887777", "segredo123");
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/l/locadora-b/clientes").contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isCreated());
    }

    @Test
    void senhaCurtaRecusa() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "12345678900", "31988887777", "12345")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A senha precisa ter pelo menos 6 caracteres"));
    }

    @Test
    void cadastroSemCelularOuComCpfInvalidoRecusa() throws Exception {
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "12345678900", "", "segredo123")))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/l/locadora-a/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "123", "31988887777", "segredo123")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("CPF inválido"));
    }

    @Test
    void cadastroEmLocadoraInativaDa404() throws Exception {
        locadoraB.setAtiva(false);
        locadoras.saveAndFlush(locadoraB);

        mvc.perform(post("/api/l/locadora-b/clientes").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("Ana", "12345678900", "31988887777", "segredo123")))
            .andExpect(status().isNotFound());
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

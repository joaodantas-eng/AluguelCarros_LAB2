package br.pucminas.aluguelcarros.consultas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.sun.net.httpserver.HttpServer;

import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Consultas FIPE, CEP e CNPJ contra um servidor HTTP falso local (nunca a internet). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class ConsultasIT {

    /** Resposta pronta do servidor falso: status e corpo JSON por caminho. */
    private record Resposta(int status, String corpo) {
    }

    private static final Map<String, Resposta> RESPOSTAS = new ConcurrentHashMap<>();
    private static final Map<String, AtomicInteger> CHAMADAS = new ConcurrentHashMap<>();
    private static final HttpServer SERVIDOR = iniciarServidor();

    private static HttpServer iniciarServidor() {
        try {
            HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            servidor.createContext("/", troca -> {
                String caminho = troca.getRequestURI().getPath();
                CHAMADAS.computeIfAbsent(caminho, c -> new AtomicInteger()).incrementAndGet();
                Resposta r = RESPOSTAS.getOrDefault(caminho, new Resposta(404, "{}"));
                byte[] bytes = r.corpo().getBytes(StandardCharsets.UTF_8);
                troca.getResponseHeaders().add("Content-Type", "application/json");
                troca.sendResponseHeaders(r.status(), bytes.length);
                troca.getResponseBody().write(bytes);
                troca.close();
            });
            servidor.start();
            return servidor;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void apontarParaServidorFalso(DynamicPropertyRegistry registro) {
        String base = "http://127.0.0.1:" + SERVIDOR.getAddress().getPort();
        registro.add("consultas.fipe.url", () -> base + "/fipe");
        registro.add("consultas.brasilapi.url", () -> base + "/brasilapi");
    }

    @AfterAll
    static void pararServidor() {
        SERVIDOR.stop(0);
    }

    @Autowired MockMvc mvc;
    @Autowired CacheExpiravel cache;
    @Autowired LocadoraRepository locadoras;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired ClienteRepository clientes;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;

    Locadora locadora;
    Cliente cliente;
    String tokenDono;
    String tokenAtendente;
    String tokenCliente;

    @BeforeEach
    void criarDados() {
        cache.limpar();
        RESPOSTAS.clear();
        CHAMADAS.clear();
        Locadora l = new Locadora();
        l.setNome("Consultas");
        l.setSlug("consultas");
        l.setCnpj("77777777000177");
        l.setCorPrincipal("#1A5FD0");
        l.setEndereco("Rua Teste, 1");
        l.setTelefone("31999990000");
        l.setWhatsapp("31999990000");
        l.setIntervaloEntreAlugueisDias(2);
        locadora = locadoras.save(l);
        tokenDono = tokens.gerar(funcionario("dono@consultas.com", PapelFuncionario.DONO));
        tokenAtendente = tokens.gerar(funcionario("atendente@consultas.com", PapelFuncionario.ATENDENTE));
        Cliente c = new Cliente();
        c.setNome("Ana");
        c.setCpf("12345678911");
        c.setCelular("31988887777");
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(locadora);
        cliente = clientes.save(c);
        tokenCliente = tokens.gerar(cliente);
    }

    @AfterEach
    void apagarDados() {
        clientes.delete(cliente);
        funcionarios.deleteAll(funcionarios.findAll().stream()
                .filter(f -> f.getLocadora().getId().equals(locadora.getId())).toList());
        locadoras.delete(locadora);
    }

    @Test
    void listaMarcas() throws Exception {
        RESPOSTAS.put("/fipe/cars/brands", new Resposta(200,
                "[{\"code\":\"23\",\"name\":\"GM - Chevrolet\"},{\"code\":\"59\",\"name\":\"VW - VolksWagen\"}]"));

        mvc.perform(comToken(get("/api/locadora/consultas/fipe/marcas"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].codigo").value("23"))
            .andExpect(jsonPath("$[0].nome").value("GM - Chevrolet"));
    }

    @Test
    void listaModelosEAnos() throws Exception {
        RESPOSTAS.put("/fipe/cars/brands/23/models", new Resposta(200, "[{\"code\":\"5940\",\"name\":\"Onix 1.0\"}]"));
        RESPOSTAS.put("/fipe/cars/brands/23/models/5940/years",
                new Resposta(200, "[{\"code\":\"2023-1\",\"name\":\"2023 Gasolina\"}]"));

        mvc.perform(comToken(get("/api/locadora/consultas/fipe/marcas/23/modelos"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].nome").value("Onix 1.0"));
        mvc.perform(comToken(get("/api/locadora/consultas/fipe/marcas/23/modelos/5940/anos"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].codigo").value("2023-1"));
    }

    @Test
    void detalheConverteValor() throws Exception {
        RESPOSTAS.put("/fipe/cars/brands/23/models/5940/years/2023-1", new Resposta(200,
                "{\"brand\":\"GM - Chevrolet\",\"model\":\"Onix 1.0\",\"modelYear\":2023,\"fuel\":\"Gasolina\","
                + "\"codeFipe\":\"004001-0\",\"price\":\"R$ 98.765,00\",\"referenceMonth\":\"novembro de 2026\"}"));

        mvc.perform(comToken(get("/api/locadora/consultas/fipe/marcas/23/modelos/5940/anos/2023-1"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.marca").value("GM - Chevrolet"))
            .andExpect(jsonPath("$.modelo").value("Onix 1.0"))
            .andExpect(jsonPath("$.ano").value(2023))
            .andExpect(jsonPath("$.combustivel").value("Gasolina"))
            .andExpect(jsonPath("$.codigoFipe").value("004001-0"))
            .andExpect(jsonPath("$.valor").value(98765.00))
            .andExpect(jsonPath("$.mesReferencia").value("novembro de 2026"));
    }

    @Test
    void segundaChamadaUsaCache() throws Exception {
        RESPOSTAS.put("/fipe/cars/brands/59/models", new Resposta(200, "[{\"code\":\"1\",\"name\":\"Gol\"}]"));

        for (int i = 0; i < 2; i++) {
            mvc.perform(comToken(get("/api/locadora/consultas/fipe/marcas/59/modelos"), tokenDono))
                .andExpect(status().isOk());
        }
        assertThat(CHAMADAS.get("/fipe/cars/brands/59/models")).hasValue(1);
    }

    @Test
    void apiForaDoArDa503ENaoGuardaFalhaNoCache() throws Exception {
        RESPOSTAS.put("/fipe/cars/brands/77/models", new Resposta(500, "{}"));
        mvc.perform(comToken(get("/api/locadora/consultas/fipe/marcas/77/modelos"), tokenDono))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.mensagem")
                    .value("A consulta automática está indisponível agora. Preencha os dados à mão."));

        RESPOSTAS.put("/fipe/cars/brands/77/models", new Resposta(200, "[{\"code\":\"9\",\"name\":\"Uno\"}]"));
        mvc.perform(comToken(get("/api/locadora/consultas/fipe/marcas/77/modelos"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].nome").value("Uno"));
        assertThat(CHAMADAS.get("/fipe/cars/brands/77/models")).hasValue(2);
    }

    @Test
    void falhasDasConsultasVaoParaOLogEmWarnSemDadoPessoal(CapturedOutput saida) throws Exception {
        RESPOSTAS.put("/fipe/cars/brands/88/models", new Resposta(500, "{}"));
        RESPOSTAS.put("/brasilapi/cep/v2/30130099", new Resposta(502, "{}"));
        RESPOSTAS.put("/brasilapi/cnpj/v1/19131243000197", new Resposta(429, "{}"));

        mvc.perform(comToken(get("/api/locadora/consultas/fipe/marcas/88/modelos"), tokenDono))
            .andExpect(status().isServiceUnavailable());
        mvc.perform(comToken(get("/api/locadora/consultas/cep/30130099"), tokenDono))
            .andExpect(status().isServiceUnavailable());
        mvc.perform(comToken(get("/api/locadora/consultas/cnpj/19131243000197"), tokenDono))
            .andExpect(status().isServiceUnavailable());

        assertThat(saida.getOut()).contains("WARN")
                .contains("Consulta externa falhou: servico=FIPE status=500")
                .contains("Consulta externa falhou: servico=CEP status=502")
                .contains("Consulta externa falhou: servico=CNPJ status=429")
                .doesNotContain("30130099")
                .doesNotContain("19131243000197");
    }

    @Test
    void limiteEstouradoDa503() throws Exception {
        RESPOSTAS.put("/fipe/cars/brands", new Resposta(429, "{}"));
        mvc.perform(comToken(get("/api/locadora/consultas/fipe/marcas"), tokenDono))
            .andExpect(status().isServiceUnavailable());
    }

    @Test
    void cepEncontradoNormalizaDigitos() throws Exception {
        RESPOSTAS.put("/brasilapi/cep/v2/30130010", new Resposta(200,
                "{\"cep\":\"30130010\",\"state\":\"MG\",\"city\":\"Belo Horizonte\","
                + "\"neighborhood\":\"Centro\",\"street\":\"Avenida Afonso Pena\"}"));

        mvc.perform(comToken(get("/api/locadora/consultas/cep/30130-010"), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cep").value("30130010"))
            .andExpect(jsonPath("$.logradouro").value("Avenida Afonso Pena"))
            .andExpect(jsonPath("$.bairro").value("Centro"))
            .andExpect(jsonPath("$.cidade").value("Belo Horizonte"))
            .andExpect(jsonPath("$.uf").value("MG"));
    }

    @Test
    void cepInexistenteDa404() throws Exception {
        RESPOSTAS.put("/brasilapi/cep/v2/99999999", new Resposta(404, "{\"message\":\"CEP não encontrado\"}"));
        mvc.perform(comToken(get("/api/locadora/consultas/cep/99999999"), tokenAtendente))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensagem").value("CEP não encontrado"));
    }

    @Test
    void cepComTamanhoErradoDa400SemChamarAApi() throws Exception {
        mvc.perform(comToken(get("/api/locadora/consultas/cep/123"), tokenAtendente))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("CEP inválido"));
        assertThat(CHAMADAS).isEmpty();
    }

    @Test
    void donoConsultaCnpj() throws Exception {
        RESPOSTAS.put("/brasilapi/cnpj/v1/19131243000197", new Resposta(200,
                "{\"cnpj\":\"19131243000197\",\"razao_social\":\"Locadora Exemplo Ltda\",\"nome_fantasia\":\"Exemplo\","
                + "\"logradouro\":\"Rua A\",\"numero\":\"10\",\"bairro\":\"Centro\",\"municipio\":\"Belo Horizonte\","
                + "\"uf\":\"MG\",\"cep\":\"30130010\"}"));

        mvc.perform(comToken(get("/api/locadora/consultas/cnpj/19.131.243.0001-97"), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cnpj").value("19131243000197"))
            .andExpect(jsonPath("$.razaoSocial").value("Locadora Exemplo Ltda"))
            .andExpect(jsonPath("$.nomeFantasia").value("Exemplo"))
            .andExpect(jsonPath("$.endereco").value("Rua A, 10 - Centro, Belo Horizonte/MG - CEP 30130010"));
    }

    @Test
    void atendenteNaoConsultaCnpj() throws Exception {
        mvc.perform(comToken(get("/api/locadora/consultas/cnpj/19131243000197"), tokenAtendente))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.mensagem").exists());
        assertThat(CHAMADAS).isEmpty();
    }

    @Test
    void cnpjInvalidoDa400ECnpjInexistenteDa404() throws Exception {
        mvc.perform(comToken(get("/api/locadora/consultas/cnpj/123"), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("CNPJ inválido"));
        mvc.perform(comToken(get("/api/locadora/consultas/cnpj/00000000000000"), tokenDono))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.mensagem").value("CNPJ não encontrado"));
    }

    @Test
    void clienteNaoAcessaConsultas() throws Exception {
        mvc.perform(comToken(get("/api/locadora/consultas/fipe/marcas"), tokenCliente))
            .andExpect(status().isForbidden());
        assertThat(CHAMADAS).isEmpty();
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

    private static MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }
}

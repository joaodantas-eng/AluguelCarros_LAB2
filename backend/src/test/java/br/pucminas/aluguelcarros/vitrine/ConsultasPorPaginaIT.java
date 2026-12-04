package br.pucminas.aluguelcarros.vitrine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import br.pucminas.aluguelcarros.midia.FotoAutomovel;
import br.pucminas.aluguelcarros.midia.FotoAutomovelRepository;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.BloqueioAutomovel;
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
import br.pucminas.aluguelcarros.repository.BloqueioRepository;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.RelogioDeTesteConfig;
import br.pucminas.aluguelcarros.seguranca.TokenService;
import jakarta.persistence.EntityManagerFactory;

/**
 * Prova que o número de comandos SQL de uma página não cresce com a quantidade de carros nem de pedidos.
 * Sem @Transactional de propósito: dentro de uma transação do teste o cache da sessão esconderia as consultas.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class ConsultasPorPaginaIT {

    @Autowired MockMvc mvc;
    @Autowired EntityManagerFactory fabrica;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired FotoAutomovelRepository fotos;
    @Autowired BloqueioRepository bloqueios;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;

    Locadora locadora;
    String tokenDono;
    Funcionario dono;
    int proximaFrota;

    @BeforeEach
    void criarLocadora() {
        locadora = new Locadora();
        locadora.setNome("Consultas");
        locadora.setSlug("consultas-pagina");
        locadora.setCnpj("55555555000155");
        locadora.setCorPrincipal("#1A5FD0");
        locadora.setEndereco("Rua Teste, 1");
        locadora.setTelefone("31999990000");
        locadora.setWhatsapp("31999990000");
        locadora.setIntervaloEntreAlugueisDias(1);
        locadora = locadoras.save(locadora);
        dono = new Funcionario();
        dono.setNome("Dono");
        dono.setEmail("dono@consultas-pagina.com");
        dono.setPapel(PapelFuncionario.DONO);
        dono.setSenha(encoder.encode("segredo123"));
        dono.setLocadora(locadora);
        dono = funcionarios.save(dono);
        tokenDono = tokens.gerar(dono);
        proximaFrota = 1;
    }

    @AfterEach
    void apagarDados() {
        Long id = locadora.getId();
        pedidos.deleteAll(pedidos.findAll().stream().filter(p -> p.getLocadora().getId().equals(id)).toList());
        List<Automovel> carros = automoveis.findAll().stream().filter(a -> a.getLocadora().getId().equals(id)).toList();
        bloqueios.deleteAll(bloqueios.findAll().stream()
                .filter(b -> carros.stream().anyMatch(c -> c.getId().equals(b.getAutomovel().getId()))).toList());
        fotos.deleteAll(fotos.findAll().stream()
                .filter(f -> carros.stream().anyMatch(c -> c.getId().equals(f.getAutomovel().getId()))).toList());
        clientes.deleteAll(clientes.findAll().stream().filter(c -> c.getLocadora().getId().equals(id)).toList());
        funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> f.getLocadora().getId().equals(id)).toList());
        automoveis.deleteAll(carros);
        locadoras.deleteById(id);
    }

    @Test
    void listaDaVitrineNaoCresceComOsCarros() throws Exception {
        criarCarros(3);
        long comTres = comandosDe(() -> chamar(get("/api/l/consultas-pagina/automoveis")
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-14T09:00")));

        criarCarros(9);
        long comDoze = comandosDe(() -> chamar(get("/api/l/consultas-pagina/automoveis")
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-14T09:00")));

        assertThat(comDoze).isEqualTo(comTres);
    }

    @Test
    void resumoDaVitrineNaoCresceComOsCarros() throws Exception {
        criarCarros(3);
        long comTres = comandosDe(() -> chamar(get("/api/l/consultas-pagina/resumo")
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-14T09:00")));

        criarCarros(9);
        long comDoze = comandosDe(() -> chamar(get("/api/l/consultas-pagina/resumo")
                .param("retirada", "2026-12-12T09:00").param("devolucao", "2026-12-14T09:00")));

        assertThat(comDoze).isEqualTo(comTres);
    }

    @Test
    void listaDePedidosDaEquipeNaoCresceComOsPedidos() throws Exception {
        List<Automovel> carros = criarCarros(3);
        criarPedidos(carros, 3);
        // A primeira leitura do token põe no cache a hora da troca de senha (ValidadorDeSessao); fora da medida
        chamar(get("/api/locadora/pedidos").param("size", "50").header("Authorization", "Bearer " + tokenDono));
        long comTres = comandosDe(() -> chamar(get("/api/locadora/pedidos").param("size", "50")
                .header("Authorization", "Bearer " + tokenDono)));

        criarPedidos(criarCarros(9), 9);
        long comDoze = comandosDe(() -> chamar(get("/api/locadora/pedidos").param("size", "50")
                .header("Authorization", "Bearer " + tokenDono)));

        assertThat(comDoze).isEqualTo(comTres);
    }

    // ---------- apoio ----------

    private long comandosDe(Runnable chamada) {
        Statistics estatisticas = fabrica.unwrap(SessionFactory.class).getStatistics();
        estatisticas.clear();
        chamada.run();
        return estatisticas.getPrepareStatementCount();
    }

    private void chamar(MockHttpServletRequestBuilder requisicao) {
        try {
            mvc.perform(requisicao).andExpect(status().isOk()).andExpect(jsonPath("$").exists());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private List<Automovel> criarCarros(int quantos) {
        java.util.ArrayList<Automovel> criados = new java.util.ArrayList<>();
        for (int i = 0; i < quantos; i++) {
            int frota = proximaFrota++;
            Automovel a = new Automovel();
            a.setLocadora(locadora);
            a.setMarca("GM - Chevrolet");
            a.setModelo("ONIX HATCH 1.0");
            a.setAno(2024);
            a.setCor("Branco");
            a.setPlaca("PLC" + String.format("%04d", frota));
            a.setNumeroFrota(frota);
            a.setCategoria(Categoria.values()[frota % Categoria.values().length]);
            a.setCambio(Cambio.MANUAL);
            a.setLugares(5);
            a.setMalas(2);
            a.setValorDiaria(new BigDecimal("100.00").add(BigDecimal.valueOf(frota)));
            a.setAtivo(true);
            a.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH, DocumentoExigido.COMPROVANTE_RESIDENCIA));
            a.setItensIncluidos(new java.util.ArrayList<>(List.of("Km livre", "Seguro")));
            a = automoveis.save(a);
            fotos.save(new FotoAutomovel(a, 0, "image/png", new byte[] {1}, LocalDateTime.parse("2026-11-24T10:00")));
            // Um bloqueio por carro: os bloqueios da página também vêm numa consulta só
            bloqueios.save(new BloqueioAutomovel(a, LocalDateTime.parse("2026-12-20T00:00"),
                    LocalDateTime.parse("2026-12-22T00:00"), "Revisão", LocalDateTime.parse("2026-11-24T10:00"), dono));
            criados.add(a);
        }
        return criados;
    }

    // Um pedido por carro e um cliente diferente por pedido
    private void criarPedidos(List<Automovel> carros, int quantos) {
        for (int i = 0; i < quantos; i++) {
            Automovel carro = carros.get(i);
            Cliente c = new Cliente();
            c.setNome("Cliente " + carro.getNumeroFrota());
            c.setCpf(String.format("%011d", 90000000000L + carro.getNumeroFrota()));
            c.setCelular("31988887777");
            c.setSenha(encoder.encode("segredo123"));
            c.setLocadora(locadora);
            c = clientes.save(c);

            PedidoAluguel p = new PedidoAluguel();
            p.setLocadora(locadora);
            p.setCliente(c);
            p.setAutomovel(carro);
            p.setRetirada(LocalDateTime.parse("2026-12-13T09:00"));
            p.setDevolucao(LocalDateTime.parse("2026-12-15T09:00"));
            p.setStatus(StatusPedido.APROVADO);
            p.setCriadoEm(LocalDateTime.parse("2026-11-24T10:00"));
            p.setValorDiaria(carro.getValorDiaria());
            p.setQuantidadeDiarias(2);
            p.setValorTotal(carro.getValorDiaria().multiply(BigDecimal.TWO));
            pedidos.save(p);
        }
    }
}

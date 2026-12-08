package br.pucminas.aluguelcarros.locadora;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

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

import br.pucminas.aluguelcarros.midia.FotoAutomovel;
import br.pucminas.aluguelcarros.midia.FotoAutomovelRepository;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PapelFuncionario;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Primeiros passos da locadora nova: só o dono, sempre da locadora do token. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PrimeirosPassosIT {

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired FotoAutomovelRepository fotos;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;

    Locadora locadora;
    Locadora outra;
    String tokenDono;
    String tokenAtendente;
    String tokenDonoOutra;

    @BeforeEach
    void criarDados() {
        locadora = locadora("Passos Teste", "passos-teste", "78787878000101");
        outra = locadora("Passos Outra", "passos-outra", "78787878000202");
        tokenDono = tokens.gerar(funcionario(locadora, "dono@passos-teste.com", PapelFuncionario.DONO));
        tokenAtendente = tokens.gerar(funcionario(locadora, "atendente@passos-teste.com", PapelFuncionario.ATENDENTE));
        tokenDonoOutra = tokens.gerar(funcionario(outra, "dono@passos-outra.com", PapelFuncionario.DONO));
    }

    @AfterEach
    void apagarDados() {
        for (Locadora l : List.of(locadora, outra)) {
            Long id = l.getId();
            for (Automovel a : automoveis.findAll().stream().filter(x -> x.getLocadora().getId().equals(id)).toList()) {
                fotos.resumosDoCarro(a.getId()).forEach(r -> fotos.deleteById(r.getId()));
                automoveis.delete(a);
            }
            funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> f.getLocadora().getId().equals(id)).toList());
            locadoras.deleteById(id);
        }
    }

    @Test
    void locadoraNovaTemZeroDeCinco() throws Exception {
        mvc.perform(get("/api/locadora/primeiros-passos").header("Authorization", "Bearer " + tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.feitos").value(0))
            .andExpect(jsonPath("$.total").value(5))
            .andExpect(jsonPath("$.oculto").value(false))
            .andExpect(jsonPath("$.passos.length()").value(5))
            .andExpect(jsonPath("$.passos[0].chave").value("LOGO"))
            .andExpect(jsonPath("$.passos[1].chave").value("WHATSAPP"))
            .andExpect(jsonPath("$.passos[2].chave").value("PRIMEIRO_CARRO"))
            .andExpect(jsonPath("$.passos[3].chave").value("FOTOS"))
            .andExpect(jsonPath("$.passos[4].chave").value("CONFIGURACOES"))
            .andExpect(jsonPath("$.passos[0].feito").value(false));
    }

    @Test
    void comLogoWhatsappCarroFotoEConfiguracoesSalvasTemCincoDeCinco() throws Exception {
        Locadora l = locadoras.findById(locadora.getId()).orElseThrow();
        l.setLogoTipo("image/png");
        l.setLogoAtualizadoEm(LocalDateTime.now());
        l.setWhatsapp("31999990000");
        locadoras.save(l);
        Automovel carro = carro(locadora, true, 1);
        fotos.save(new FotoAutomovel(carro, 0, "image/png", new byte[] {1, 2, 3}, LocalDateTime.now()));

        mvc.perform(get("/api/locadora/primeiros-passos").header("Authorization", "Bearer " + tokenDono))
            .andExpect(jsonPath("$.feitos").value(4));

        mvc.perform(put("/api/locadora/configuracoes").header("Authorization", "Bearer " + tokenDono)
                .contentType(MediaType.APPLICATION_JSON).content(configJson()))
            .andExpect(status().isOk());

        mvc.perform(get("/api/locadora/primeiros-passos").header("Authorization", "Bearer " + tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.feitos").value(5))
            .andExpect(jsonPath("$.passos[?(@.feito == false)]").isEmpty());
    }

    @Test
    void carroInativoNaoContaEFotoDeOutraLocadoraNaoConta() throws Exception {
        carro(locadora, false, 1);
        Automovel alheio = carro(outra, true, 2);
        fotos.save(new FotoAutomovel(alheio, 0, "image/png", new byte[] {1}, LocalDateTime.now()));

        mvc.perform(get("/api/locadora/primeiros-passos").header("Authorization", "Bearer " + tokenDono))
            .andExpect(jsonPath("$.passos[2].feito").value(false))
            .andExpect(jsonPath("$.passos[3].feito").value(false))
            .andExpect(jsonPath("$.feitos").value(0));
        mvc.perform(get("/api/locadora/primeiros-passos").header("Authorization", "Bearer " + tokenDonoOutra))
            .andExpect(jsonPath("$.passos[2].feito").value(true))
            .andExpect(jsonPath("$.passos[3].feito").value(true));
    }

    @Test
    void esconderGravaESoDaLocadoraDoToken() throws Exception {
        mvc.perform(put("/api/locadora/primeiros-passos/oculto").header("Authorization", "Bearer " + tokenDono))
            .andExpect(status().isNoContent());

        mvc.perform(get("/api/locadora/primeiros-passos").header("Authorization", "Bearer " + tokenDono))
            .andExpect(jsonPath("$.oculto").value(true));
        mvc.perform(get("/api/locadora/primeiros-passos").header("Authorization", "Bearer " + tokenDonoOutra))
            .andExpect(jsonPath("$.oculto").value(false));
    }

    @Test
    void atendenteRecebe403() throws Exception {
        mvc.perform(get("/api/locadora/primeiros-passos").header("Authorization", "Bearer " + tokenAtendente))
            .andExpect(status().isForbidden());
        mvc.perform(put("/api/locadora/primeiros-passos/oculto").header("Authorization", "Bearer " + tokenAtendente))
            .andExpect(status().isForbidden());
    }

    @Test
    void semTokenRecebe401() throws Exception {
        mvc.perform(get("/api/locadora/primeiros-passos")).andExpect(status().isUnauthorized());
    }

    // ---------- apoio ----------

    private static String configJson() {
        return "{\"nome\":\"Config Teste\",\"cor\":\"AZUL\",\"modoAprovacao\":\"POR_PEDIDO\",\"regrasAluguel\":null,"
                + "\"endereco\":\"Rua Nova, 10\",\"telefone\":\"3133334444\",\"whatsapp\":\"31988887777\","
                + "\"intervaloEntreAlugueisDias\":1}";
    }

    // WhatsApp em branco: a locadora ainda não preencheu
    private Locadora locadora(String nome, String slug, String cnpj) {
        Locadora l = new Locadora();
        l.setNome(nome);
        l.setSlug(slug);
        l.setCnpj(cnpj);
        l.setCorPrincipal("#1A5FD0");
        l.setEndereco("Rua Teste, 1");
        l.setTelefone("31999990000");
        l.setWhatsapp("");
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

    private Automovel carro(Locadora l, boolean ativo, int frota) {
        Automovel a = new Automovel();
        a.setLocadora(l);
        a.setMarca("GM - Chevrolet");
        a.setModelo("ONIX HATCH 1.0");
        a.setAno(2024);
        a.setCor("Branco");
        a.setPlaca((l == locadora ? "PAS" : "OUT") + String.format("%04d", frota));
        a.setNumeroFrota(frota);
        a.setCategoria(Categoria.values()[frota % Categoria.values().length]);
        a.setCambio(Cambio.MANUAL);
        a.setLugares(5);
        a.setMalas(2);
        a.setValorDiaria(new BigDecimal("100.00"));
        a.setAtivo(ativo);
        a.setDocumentosExigidos(EnumSet.of(DocumentoExigido.CNH));
        a.setItensIncluidos(new ArrayList<>(List.of("Seguro")));
        return automoveis.save(a);
    }
}

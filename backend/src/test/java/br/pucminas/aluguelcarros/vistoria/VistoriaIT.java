package br.pucminas.aluguelcarros.vistoria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.imageio.ImageIO;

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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import br.pucminas.aluguelcarros.contrato.ContratoLocacao;
import br.pucminas.aluguelcarros.contrato.ContratoRepository;
import br.pucminas.aluguelcarros.contrato.SituacaoContrato;
import br.pucminas.aluguelcarros.midia.ImagensDeTeste;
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
import tools.jackson.databind.ObjectMapper;

/** Vistoria com fotos: envio, limites, quando apagar, isolamento e exclusão de conta. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RelogioDeTesteConfig.class)
class VistoriaIT {

    private static final LocalDateTime AGORA = LocalDateTime.parse("2026-12-12T10:00");
    private static final AtomicInteger SEQUENCIA = new AtomicInteger();
    private static final String FIXA = "Esta foto já faz parte da vistoria e não pode ser apagada";

    @Autowired MockMvc mvc;
    @Autowired LocadoraRepository locadoras;
    @Autowired AutomovelRepository automoveis;
    @Autowired ClienteRepository clientes;
    @Autowired FuncionarioRepository funcionarios;
    @Autowired PedidoRepository pedidos;
    @Autowired ContratoRepository contratos;
    @Autowired FotoVistoriaRepository fotos;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired RelogioDeTeste relogio;
    @Autowired ObjectMapper json;

    Locadora locadora;
    Locadora outra;
    Automovel carro;
    Cliente ana;
    Cliente bia;
    Funcionario atendente;
    Funcionario dono;
    String tokenAna;
    String tokenBia;
    String tokenDono;
    String tokenAtendente;
    String tokenOutra;

    @BeforeEach
    void criarDados() {
        definirAgora(AGORA);
        locadora = locadoras.save(locadora("Vistoria A", "vistoria-a", "73737373000173"));
        outra = locadoras.save(locadora("Vistoria B", "vistoria-b", "74747474000174"));
        carro = automoveis.save(carro(locadora, "VIS1A23"));
        ana = clientes.save(cliente(locadora, "Ana Souza", "12345678900"));
        bia = clientes.save(cliente(locadora, "Bia Lima", "98765432100"));
        tokenAna = tokens.gerar(ana);
        tokenBia = tokens.gerar(bia);
        dono = funcionario(locadora, "dono@vistoria-a.com", PapelFuncionario.DONO);
        tokenDono = tokens.gerar(dono);
        atendente = funcionario(locadora, "atendente@vistoria-a.com", PapelFuncionario.ATENDENTE);
        tokenAtendente = tokens.gerar(atendente);
        tokenOutra = tokens.gerar(funcionario(outra, "dono@vistoria-b.com", PapelFuncionario.DONO));
    }

    @AfterEach
    void apagarDados() {
        relogio.voltarAoNormal();
        List<Long> minhas = List.of(locadora.getId(), outra.getId());
        contratos.deleteAll(contratos.findAll().stream().filter(c -> minhas.contains(c.getLocadoraId())).toList());
        // As fotos de vistoria saem junto com o pedido (ON DELETE CASCADE)
        pedidos.deleteAll(pedidos.findAll().stream().filter(p -> minhas.contains(p.getLocadora().getId())).toList());
        clientes.deleteAll(clientes.findAll().stream().filter(c -> minhas.contains(c.getLocadora().getId())).toList());
        funcionarios.deleteAll(funcionarios.findAll().stream().filter(f -> minhas.contains(f.getLocadora().getId())).toList());
        automoveis.deleteAll(automoveis.findAll().stream().filter(a -> minhas.contains(a.getLocadora().getId())).toList());
        locadoras.deleteAllById(minhas);
    }

    // ---------- envio e listagem ----------

    @Test
    void enviaEListaAsFotosDaVistoria() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(ana, StatusPedido.RETIRADO));
        byte[] png = png();

        String corpo = mvc.perform(enviar(p, "RETIRADA", png, tokenAtendente))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.momento").value("RETIRADA"))
            .andExpect(jsonPath("$.ordem").value(0))
            .andExpect(jsonPath("$.criadaEm").value("2026-12-12T10:00:00"))
            .andReturn().getResponse().getContentAsString();
        long fotoId = json.readTree(corpo).get("id").asLong();
        mvc.perform(enviar(p, "RETIRADA", png, tokenDono))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.ordem").value(1));

        assertThat(fotos.findById(fotoId).orElseThrow().getEnviadaPor().getId()).isEqualTo(atendente.getId());

        mvc.perform(comToken(get(rotaEquipe(p)), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RETIRADO"))
            .andExpect(jsonPath("$.devolucaoReal").doesNotExist())
            .andExpect(jsonPath("$.fotos.length()").value(2))
            .andExpect(jsonPath("$.fotos[0].id").value(fotoId))
            .andExpect(jsonPath("$.fotos[0].momento").value("RETIRADA"))
            .andExpect(jsonPath("$.fotos[0].bytes").doesNotExist());

        mvc.perform(comToken(get(rotaEquipe(p) + "/" + fotoId), tokenAtendente))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"))
            .andExpect(content().bytes(png));

        // O cliente dono do pedido vê as mesmas fotos, só leitura
        mvc.perform(comToken(get(rotaCliente(p)), tokenAna))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fotos.length()").value(2));
        mvc.perform(comToken(get(rotaCliente(p) + "/" + fotoId), tokenAna))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"))
            .andExpect(content().bytes(png));
    }

    @Test
    void fotoDaRetiradaTambemVaiComOPedidoDevolvido() throws Exception {
        PedidoAluguel p = pedidos.save(devolvido(pedido(ana, StatusPedido.DEVOLVIDO), AGORA.minusHours(1)));
        mvc.perform(enviar(p, "RETIRADA", png(), tokenDono)).andExpect(status().isCreated());
        mvc.perform(enviar(p, "DEVOLUCAO", png(), tokenDono))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.momento").value("DEVOLUCAO"))
            .andExpect(jsonPath("$.ordem").value(0));
    }

    @Test
    void decimaTerceiraFotoDoMesmoMomentoDa400() throws Exception {
        PedidoAluguel p = pedidos.save(devolvido(pedido(ana, StatusPedido.DEVOLVIDO), AGORA.minusHours(1)));
        byte[] png = png();
        for (int i = 0; i < 12; i++) {
            mvc.perform(enviar(p, "RETIRADA", png, tokenDono)).andExpect(status().isCreated());
        }
        mvc.perform(enviar(p, "RETIRADA", png, tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Cada momento da vistoria pode ter no máximo 12 fotos"));
        // O limite é por momento: a devolução ainda tem espaço
        mvc.perform(enviar(p, "DEVOLUCAO", png, tokenDono)).andExpect(status().isCreated());
    }

    @Test
    void fotoGrandeDaVistoriaSaiReduzidaEAcimaDe40MegapixelsERecusada() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(ana, StatusPedido.RETIRADO));
        long fotoId = json.readTree(mvc.perform(enviar(p, "RETIRADA", ImagensDeTeste.jpeg(4000, 3000), tokenDono))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        byte[] gravada = mvc.perform(comToken(get(rotaEquipe(p) + "/" + fotoId), tokenDono))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/jpeg"))
            .andReturn().getResponse().getContentAsByteArray();
        BufferedImage lida = ImageIO.read(new java.io.ByteArrayInputStream(gravada));
        assertThat(lida.getWidth()).isEqualTo(1600);
        assertThat(lida.getHeight()).isEqualTo(1200);

        mvc.perform(enviar(p, "RETIRADA", ImagensDeTeste.pngDeCorUnica(7000, 6000), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A imagem é grande demais. Envie uma foto de até 40 megapixels."));
        assertThat(fotos.countByPedidoId(p.getId())).isEqualTo(1);
    }

    @Test
    void pedidoEMomentoSaoConferidosAntesDeLerAFoto() throws Exception {
        // Com momento errado ou pedido de outra locadora, a foto nem é lida: sai o erro do pedido, não o da foto
        PedidoAluguel p = pedidos.save(pedido(ana, StatusPedido.APROVADO));
        byte[] enorme = ImagensDeTeste.pngDeCorUnica(7000, 6000);
        mvc.perform(enviar(p, "QUALQUER", enorme, tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Escolha se a foto é da retirada ou da devolução"));
        mvc.perform(enviar(p, "RETIRADA", enorme, tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("As fotos da retirada só são aceitas com o carro retirado ou devolvido"));
        mvc.perform(enviar(p, "RETIRADA", enorme, tokenOutra)).andExpect(status().isNotFound());
    }

    @Test
    void fotoDaDevolucaoComOPedidoRetiradoDa400() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(ana, StatusPedido.RETIRADO));
        mvc.perform(enviar(p, "DEVOLUCAO", png(), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("As fotos da devolução só são aceitas depois de registrar a devolução"));
        assertThat(fotos.countByPedidoId(p.getId())).isZero();
    }

    @Test
    void pedidoAindaNaoRetiradoNaoTemVistoria() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(ana, StatusPedido.APROVADO));
        mvc.perform(enviar(p, "RETIRADA", png(), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("As fotos da retirada só são aceitas com o carro retirado ou devolvido"));
    }

    @Test
    void tipoPelosBytesEMomentoInvalido() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(ana, StatusPedido.RETIRADO));
        byte[] texto = "nao sou imagem".getBytes(StandardCharsets.UTF_8);
        mvc.perform(enviar(p, "RETIRADA", texto, tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Envie uma foto em JPEG, PNG ou WebP"));
        mvc.perform(enviar(p, "QUALQUER", png(), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Escolha se a foto é da retirada ou da devolução"));
        mvc.perform(comToken(multipart(rotaEquipe(p)).file(arquivo(png())), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Escolha se a foto é da retirada ou da devolução"));
        mvc.perform(comToken(multipart(rotaEquipe(p)).param("momento", "RETIRADA"), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("Envie um arquivo"));
        byte[] grande = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(png(), 0, grande, 0, 8);
        mvc.perform(enviar(p, "RETIRADA", grande, tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value("A foto pode ter no máximo 5 MB"));
        assertThat(fotos.countByPedidoId(p.getId())).isZero();
    }

    // ---------- apagar ----------

    @Test
    void fotoDaRetiradaPodeSerApagadaComOPedidoRetiradoOuAte48HorasDepoisDaDevolucao() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(ana, StatusPedido.RETIRADO));
        long primeira = enviarEPegarId(p, "RETIRADA");
        long segunda = enviarEPegarId(p, "RETIRADA");
        long terceira = enviarEPegarId(p, "RETIRADA");

        mvc.perform(comToken(delete(rotaEquipe(p) + "/" + primeira), tokenAtendente)).andExpect(status().isNoContent());
        assertThat(fotos.findById(primeira)).isEmpty();
        // As que sobraram voltam a ocupar 0..n-1
        assertThat(fotos.findById(segunda).orElseThrow().getOrdem()).isZero();
        assertThat(fotos.findById(terceira).orElseThrow().getOrdem()).isEqualTo(1);

        // Devolvido há 1 hora: ainda dentro das 48 horas do registro
        PedidoAluguel atualizado = pedidos.findById(p.getId()).orElseThrow();
        devolvido(atualizado, AGORA.minusHours(1));
        atualizado.setStatus(StatusPedido.DEVOLVIDO);
        pedidos.save(atualizado);
        mvc.perform(comToken(delete(rotaEquipe(p) + "/" + segunda), tokenDono)).andExpect(status().isNoContent());

        // Passadas as 48 horas, fixa
        avancarPara(AGORA.plusHours(47).plusSeconds(1));
        mvc.perform(comToken(delete(rotaEquipe(p) + "/" + terceira), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(FIXA));
        assertThat(fotos.findById(terceira)).isPresent();
    }

    @Test
    void fotoDaRetiradaEnviadaDepoisDaDevolucaoAindaPodeSerApagadaNoPrazo() throws Exception {
        PedidoAluguel p = pedidos.save(devolvido(pedido(ana, StatusPedido.DEVOLVIDO), AGORA.minusHours(2)));
        long foto = enviarEPegarId(p, "RETIRADA");

        mvc.perform(comToken(delete(rotaEquipe(p) + "/" + foto), tokenDono)).andExpect(status().isNoContent());
        assertThat(fotos.findById(foto)).isEmpty();
    }

    @Test
    void fotoDaRetiradaDePedidoDevolvidoSemHoraDoRegistroEFixa() throws Exception {
        PedidoAluguel antigo = pedido(ana, StatusPedido.DEVOLVIDO);
        antigo.setDevolucaoReal(AGORA.minusHours(1));
        PedidoAluguel p = pedidos.save(antigo);
        long foto = fotoDireta(p, MomentoVistoria.RETIRADA);

        mvc.perform(comToken(delete(rotaEquipe(p) + "/" + foto), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(FIXA));
    }

    @Test
    void fotoDaDevolucaoPodeSerApagadaAte48HorasDepoisDaDevolucao() throws Exception {
        PedidoAluguel dentro = pedidos.save(devolvido(pedido(ana, StatusPedido.DEVOLVIDO), AGORA.minusHours(47)));
        PedidoAluguel fora = pedidos.save(devolvido(pedido(ana, StatusPedido.DEVOLVIDO), AGORA.minusHours(49)));
        long fotoDentro = enviarEPegarId(dentro, "DEVOLUCAO");
        long fotoFora = fotoDireta(fora, MomentoVistoria.DEVOLUCAO);

        mvc.perform(comToken(get(rotaEquipe(dentro)), tokenDono))
            .andExpect(jsonPath("$.apagarDevolucaoAte").value("2026-12-12T11:00:00"));

        mvc.perform(comToken(delete(rotaEquipe(fora) + "/" + fotoFora), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(FIXA));
        assertThat(fotos.findById(fotoFora)).isPresent();

        mvc.perform(comToken(delete(rotaEquipe(dentro) + "/" + fotoDentro), tokenDono)).andExpect(status().isNoContent());
        assertThat(fotos.findById(fotoDentro)).isEmpty();

        // Exatamente no fim do prazo ainda pode; um segundo depois, não
        long outraFoto = enviarEPegarId(dentro, "DEVOLUCAO");
        definirAgora(AGORA.plusHours(1));
        long noLimite = enviarEPegarId(dentro, "DEVOLUCAO");
        mvc.perform(comToken(delete(rotaEquipe(dentro) + "/" + noLimite), tokenDono)).andExpect(status().isNoContent());
        definirAgora(AGORA.plusHours(1).plusSeconds(1));
        mvc.perform(comToken(delete(rotaEquipe(dentro) + "/" + outraFoto), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(FIXA));
    }

    @Test
    void corrigirADevolucaoDepoisDoPrazoNaoReabreAVistoria() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(ana, StatusPedido.RETIRADO));
        registrarDevolucao(p, AGORA).andExpect(status().isOk());
        long foto = enviarEPegarId(p, "DEVOLUCAO");

        avancarPara(AGORA.plusHours(49));
        // O dono corrige a devolução para "agora": o prazo continua contando do primeiro registro
        registrarDevolucao(p, AGORA.plusHours(49)).andExpect(status().isOk());
        assertThat(pedidos.findById(p.getId()).orElseThrow().getDevolucaoRegistradaEm()).isEqualTo(AGORA);

        mvc.perform(comToken(delete(rotaEquipe(p) + "/" + foto), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(FIXA));
        mvc.perform(comToken(get(rotaEquipe(p)), tokenDono))
            .andExpect(jsonPath("$.apagarDevolucaoAte").value("2026-12-14T10:00:00"));
        assertThat(fotos.findById(foto)).isPresent();
    }

    @Test
    void devolucaoRegistradaHojeComDataAntigaAindaDeixaApagarPor48Horas() throws Exception {
        PedidoAluguel novo = pedido(ana, StatusPedido.RETIRADO);
        novo.setRetirada(LocalDateTime.parse("2026-12-05T09:00"));
        PedidoAluguel p = pedidos.save(novo);
        registrarDevolucao(p, AGORA.minusDays(3)).andExpect(status().isOk());
        long primeira = enviarEPegarId(p, "DEVOLUCAO");
        long segunda = enviarEPegarId(p, "DEVOLUCAO");

        mvc.perform(comToken(get(rotaEquipe(p)), tokenDono))
            .andExpect(jsonPath("$.devolucaoReal").value("2026-12-09T10:00:00"))
            .andExpect(jsonPath("$.apagarDevolucaoAte").value("2026-12-14T10:00:00"));

        avancarPara(AGORA.plusHours(47));
        mvc.perform(comToken(delete(rotaEquipe(p) + "/" + primeira), tokenDono)).andExpect(status().isNoContent());
        avancarPara(AGORA.plusHours(49));
        mvc.perform(comToken(delete(rotaEquipe(p) + "/" + segunda), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(FIXA));
    }

    @Test
    void pedidoDevolvidoAntigoSemHoraDoRegistroJaTemAVistoriaFixa() throws Exception {
        PedidoAluguel antigo = pedido(ana, StatusPedido.DEVOLVIDO);
        antigo.setDevolucaoReal(AGORA.minusHours(1));
        PedidoAluguel p = pedidos.save(antigo);
        long foto = fotoDireta(p, MomentoVistoria.DEVOLUCAO);

        mvc.perform(comToken(get(rotaEquipe(p)), tokenDono))
            .andExpect(jsonPath("$.apagarDevolucaoAte").doesNotExist());
        mvc.perform(comToken(delete(rotaEquipe(p) + "/" + foto), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(FIXA));
    }

    @Test
    void vistoriaFechadaRecusaFotoNovaMasNoInstanteDoLimiteAindaAceita() throws Exception {
        PedidoAluguel p = pedidos.save(devolvido(pedido(ana, StatusPedido.DEVOLVIDO), AGORA));
        // Limite: AGORA + 48 h (relógio parado)
        avancarPara(AGORA.plusHours(48));
        mvc.perform(enviar(p, "RETIRADA", png(), tokenDono)).andExpect(status().isCreated());
        mvc.perform(enviar(p, "DEVOLUCAO", png(), tokenDono)).andExpect(status().isCreated());

        avancarPara(AGORA.plusHours(48).plusSeconds(1));
        for (String momento : new String[] {"RETIRADA", "DEVOLUCAO"}) {
            mvc.perform(enviar(p, momento, png(), tokenDono))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("A vistoria deste pedido já está fechada: "
                        + "as fotos só podem ser enviadas até 48 horas depois de registrar a devolução."));
        }
        assertThat(fotos.count()).isEqualTo(2);
    }

    @Test
    void pedidoDevolvidoSemHoraDoRegistroJaTemAVistoriaFechadaParaFotosNovas() throws Exception {
        PedidoAluguel antigo = pedido(ana, StatusPedido.DEVOLVIDO);
        antigo.setDevolucaoReal(AGORA.minusHours(1));
        PedidoAluguel p = pedidos.save(antigo);

        mvc.perform(enviar(p, "DEVOLUCAO", png(), tokenDono))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.startsWith("A vistoria deste pedido já está fechada")));
    }

    // ---------- isolamento ----------

    @Test
    void outraLocadoraEOutroClienteRecebem404() throws Exception {
        PedidoAluguel p = pedidos.save(pedido(ana, StatusPedido.RETIRADO));
        long fotoId = enviarEPegarId(p, "RETIRADA");

        mvc.perform(comToken(get(rotaEquipe(p)), tokenOutra)).andExpect(status().isNotFound());
        mvc.perform(comToken(get(rotaEquipe(p) + "/" + fotoId), tokenOutra)).andExpect(status().isNotFound());
        mvc.perform(enviar(p, "RETIRADA", png(), tokenOutra)).andExpect(status().isNotFound());
        mvc.perform(comToken(delete(rotaEquipe(p) + "/" + fotoId), tokenOutra)).andExpect(status().isNotFound());
        assertThat(fotos.findById(fotoId)).isPresent();

        mvc.perform(comToken(get(rotaCliente(p)), tokenBia)).andExpect(status().isNotFound());
        mvc.perform(comToken(get(rotaCliente(p) + "/" + fotoId), tokenBia)).andExpect(status().isNotFound());

        // Foto de um pedido pedida pelo número de outro pedido (mesma locadora, mesmo cliente) também é 404
        PedidoAluguel outroPedido = pedidos.save(pedido(ana, StatusPedido.RETIRADO));
        mvc.perform(comToken(get(rotaEquipe(outroPedido) + "/" + fotoId), tokenDono)).andExpect(status().isNotFound());
        mvc.perform(comToken(get(rotaCliente(outroPedido) + "/" + fotoId), tokenAna)).andExpect(status().isNotFound());
        mvc.perform(comToken(delete(rotaEquipe(outroPedido) + "/" + fotoId), tokenDono)).andExpect(status().isNotFound());

        // Perfis trocados não passam
        mvc.perform(comToken(get(rotaEquipe(p)), tokenAna)).andExpect(status().isForbidden());
        mvc.perform(comToken(get(rotaCliente(p)), tokenDono)).andExpect(status().isForbidden());
        mvc.perform(get(rotaCliente(p))).andExpect(status().isUnauthorized());
    }

    // ---------- exclusão de conta ----------

    @Test
    void exclusaoDeContaApagaAsFotosDoPedidoApagadoEGuardaAsDoPedidoComContrato() throws Exception {
        PedidoAluguel comContrato = pedidos.save(devolvido(pedido(ana, StatusPedido.DEVOLVIDO), AGORA.minusHours(1)));
        contratoCompleto(comContrato);
        PedidoAluguel semContrato = pedidos.save(devolvido(pedido(ana, StatusPedido.DEVOLVIDO), AGORA.minusHours(1)));
        long guardada = enviarEPegarId(comContrato, "RETIRADA");
        long guardadaDevolucao = enviarEPegarId(comContrato, "DEVOLUCAO");
        long apagada = enviarEPegarId(semContrato, "RETIRADA");
        long apagadaDevolucao = enviarEPegarId(semContrato, "DEVOLUCAO");

        mvc.perform(comToken(delete("/api/cliente/perfil"), tokenAna).contentType(MediaType.APPLICATION_JSON).content("{\"senhaAtual\":\"segredo123\"}")).andExpect(status().isNoContent());

        assertThat(pedidos.findById(semContrato.getId())).isEmpty();
        assertThat(fotos.findById(apagada)).isEmpty();
        assertThat(fotos.findById(apagadaDevolucao)).isEmpty();
        assertThat(fotos.findById(guardada)).isPresent();
        assertThat(fotos.findById(guardadaDevolucao)).isPresent();
        mvc.perform(comToken(get(rotaEquipe(comContrato)), tokenDono))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fotos.length()").value(2));
    }

    // ---------- apoio ----------

    // Foto gravada direto no banco: simula a que já existia antes de a vistoria fechar
    private long fotoDireta(PedidoAluguel p, MomentoVistoria momento) {
        return fotos.save(new FotoVistoria(p, momento, 0, "image/png", png(), AGORA.minusDays(3), dono)).getId();
    }

    private long enviarEPegarId(PedidoAluguel p, String momento) throws Exception {
        String corpo = mvc.perform(enviar(p, momento, png(), tokenDono))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(corpo).get("id").asLong();
    }

    private static MockMultipartHttpServletRequestBuilder enviar(PedidoAluguel p, String momento, byte[] bytes,
            String token) {
        return comToken(multipart(rotaEquipe(p)).file(arquivo(bytes)).param("momento", momento), token);
    }

    private static MockMultipartFile arquivo(byte[] bytes) {
        return new MockMultipartFile("arquivo", "foto.png", "image/png", bytes);
    }

    private static String rotaEquipe(PedidoAluguel p) {
        return "/api/locadora/pedidos/" + p.getId() + "/vistoria";
    }

    private static String rotaCliente(PedidoAluguel p) {
        return "/api/cliente/pedidos/" + p.getId() + "/vistoria";
    }

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B comToken(B requisicao, String token) {
        return requisicao.header("Authorization", "Bearer " + token);
    }

    private void definirAgora(LocalDateTime agora) {
        relogio.parar(agora.atZone(RelogioConfig.FUSO).toInstant());
    }

    // Avança o relógio dias à frente: o token antigo do dono vence, então o dono "entra de novo"
    private void avancarPara(LocalDateTime agora) {
        definirAgora(agora);
        tokenDono = tokens.gerar(dono);
    }

    private void contratoCompleto(PedidoAluguel p) {
        ContratoLocacao c = new ContratoLocacao(p, p.getLocadora().getId(), "VIS" + SEQUENCIA.incrementAndGet());
        c.setSituacao(SituacaoContrato.COMPLETO);
        c.setHashGerado("a".repeat(64));
        c.setPdfFinal(("%PDF-final-" + p.getId()).getBytes(StandardCharsets.US_ASCII));
        c.setHashFinal("b".repeat(64));
        c.setClienteNome(p.getCliente().getNome());
        c.setClienteCpf(p.getCliente().getCpf());
        contratos.save(c);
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

    private static Automovel carro(Locadora locadora, String placa) {
        Automovel a = new Automovel();
        a.setLocadora(locadora);
        a.setMarca("Chevrolet");
        a.setModelo("Onix");
        a.setAno(2024);
        a.setCor("Branco");
        a.setPlaca(placa);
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

    private Cliente cliente(Locadora l, String nome, String cpf) {
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setCpf(cpf);
        c.setCelular("31988887777");
        c.setSenha(encoder.encode("segredo123"));
        c.setLocadora(l);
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

    private PedidoAluguel pedido(Cliente cliente, StatusPedido status) {
        PedidoAluguel p = new PedidoAluguel();
        p.setLocadora(locadora);
        p.setCliente(cliente);
        p.setAutomovel(carro);
        p.setRetirada(LocalDateTime.parse("2026-12-10T09:00"));
        p.setDevolucao(LocalDateTime.parse("2026-12-14T09:00"));
        p.setStatus(status);
        p.setCriadoEm(LocalDateTime.parse("2026-11-24T10:00"));
        p.setValorDiaria(new BigDecimal("200.00"));
        p.setQuantidadeDiarias(4);
        p.setValorTotal(new BigDecimal("800.00"));
        return p;
    }

    // Devolução já registrada: a data real e a hora do registro iguais
    private static PedidoAluguel devolvido(PedidoAluguel p, LocalDateTime devolucaoReal) {
        p.setDevolucaoReal(devolucaoReal);
        p.setDevolucaoRegistradaEm(devolucaoReal);
        return p;
    }

    private ResultActions registrarDevolucao(PedidoAluguel p, LocalDateTime devolucaoReal) throws Exception {
        return mvc.perform(comToken(patch("/api/locadora/pedidos/" + p.getId() + "/devolucao"), tokenDono)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"devolucaoReal\":\"" + devolucaoReal + "\"}"));
    }

    private static byte[] png() {
        try {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", saida);
            return saida.toByteArray();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }
}

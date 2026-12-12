package br.pucminas.aluguelcarros.contrato;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import br.pucminas.aluguelcarros.contrato.LeitorAssinaturas.Conferencia;
import br.pucminas.aluguelcarros.dto.PedidoResponse;
import br.pucminas.aluguelcarros.exception.ConflitoException;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.regras.RegrasDoAluguel;
import br.pucminas.aluguelcarros.repository.LocadoraLogoRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/**
 * Contrato de locação: gera o PDF, recebe as versões assinadas pelo gov.br e o "assinado no balcão".
 * Endereço, CNH e RG só entram no PDF.
 *
 * <p>Gerar e conferir PDFs (até 10 MB) leva tempo, e o pool tem só 5 conexões: por isso gerar e enviar
 * correm em três passos. (1) uma leitura curta confere as regras e junta os dados; (2) fora de transação,
 * o PDF é gerado ou lido e conferido; (3) uma transação curta trava a linha do contrato, confere de novo a
 * situação e grava. Se o contrato mudou entre (1) e (3), a resposta é 409 {@link #CONFLITO}.
 */
@Service
public class ContratoService {

    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int TAMANHO_CODIGO = 8;
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH'h'mm");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    static final long TAMANHO_MAXIMO = 10L * 1024 * 1024;
    static final String GRANDE_DEMAIS = "O contrato pode ter no máximo 10 MB";
    static final String JA_COMPLETO = "O contrato deste pedido já está completo";
    static final String NAO_CONFERE = "Este arquivo não é o contrato deste pedido. "
            + "Baixe o contrato de novo e assine esse arquivo.";
    static final String CONFLITO = "Outra pessoa alterou este contrato agora. Atualize a página e tente de novo.";
    static final String SO_APROVADO = "O contrato só pode ser assinado em pedidos aprovados";
    /** Prazo de guarda do contrato assinado (CDC), contado da devolução ou do cancelamento. */
    static final Period GUARDA = Period.ofYears(5);
    /** Contratos com as duas assinaturas (gov.br ou balcão): são os únicos guardados. */
    private static final Set<SituacaoContrato> ASSINADOS =
            EnumSet.of(SituacaoContrato.COMPLETO, SituacaoContrato.ASSINADO_BALCAO);
    static final Set<SituacaoContrato> INCOMPLETOS =
            EnumSet.of(SituacaoContrato.AGUARDANDO_CLIENTE, SituacaoContrato.ASSINADO_CLIENTE);
    /** Pedidos em que um contrato incompleto não tem mais como ser completado. */
    static final Set<StatusPedido> ENCERRADOS =
            EnumSet.of(StatusPedido.RETIRADO, StatusPedido.DEVOLVIDO, StatusPedido.CANCELADO);
    static final String SEM_CONTRATO = "Esta locadora não usa contrato pelo site";
    private static final int TAMANHO_PAGINA_BUSCA = 20;

    private final ContratoRepository contratos;
    private final PedidoRepository pedidos;
    private final LocadoraLogoRepository logos;
    private final Clock relogio;
    private final SecureRandom sorteio = new SecureRandom();
    private final TransactionTemplate leitura;
    private final TransactionTemplate gravacao;

    public ContratoService(ContratoRepository contratos, PedidoRepository pedidos,
            LocadoraLogoRepository logos, Clock relogio, PlatformTransactionManager transacoes) {
        this.contratos = contratos;
        this.pedidos = pedidos;
        this.logos = logos;
        this.relogio = relogio;
        this.leitura = new TransactionTemplate(transacoes);
        this.leitura.setReadOnly(true);
        this.gravacao = new TransactionTemplate(transacoes);
    }

    /** O que a geração do PDF precisa, lido na transação curta do passo 1. */
    private record ParaGerar(String texto, String codigo, boolean contratoExistia, LocalDateTime agora,
            byte[] logo, String logoTipo) {
    }

    /** O que o envio de uma versão assinada precisa: a versão anterior e o hash dela, para conferir no passo 3. */
    private record Anterior(byte[] pdf, String hash, String codigo) {
    }

    public byte[] gerar(UsuarioLogado cliente, Long pedidoId, DadosContratoRequest dados) {
        ParaGerar p = leitura.execute(status -> paraGerar(cliente, pedidoId, dados));
        byte[] pdf = GeradorContratoPdf.gerar(p.texto(), p.codigo(), pedidoId, p.logo(), p.logoTipo());
        String hash = sha256(pdf);
        gravacao.executeWithoutResult(status -> gravarGerado(cliente, pedidoId, p, pdf, hash));
        return pdf;
    }

    // Passo 1 da geração: regras e dados, sem travar nada
    private ParaGerar paraGerar(UsuarioLogado cliente, Long pedidoId, DadosContratoRequest dados) {
        PedidoAluguel pedido = pedidoAprovadoDoCliente(cliente, pedidoId);
        Locadora locadora = pedido.getLocadora();
        // Validação depois de trim, com as mensagens exatas (sem prefixo de campo)
        String endereco = dados.endereco() == null ? "" : dados.endereco().trim();
        if (endereco.length() < 10 || endereco.length() > 200) {
            throw new RegraNegocioException("Informe o endereço completo");
        }
        String cnh = dados.cnh() == null ? "" : dados.cnh().replaceAll("\\D", "");
        if (cnh.length() != 11) {
            throw new RegraNegocioException("O número da CNH tem 11 dígitos");
        }
        String rg = dados.rg() == null ? "" : dados.rg().trim();
        if (rg.length() < 3 || rg.length() > 20) {
            throw new RegraNegocioException("Informe o RG");
        }

        ContratoLocacao existente = contratos.findByPedidoId(pedidoId).orElse(null);
        if (existente != null && completo(existente)) {
            throw new RegraNegocioException(JA_COMPLETO);
        }
        String codigo = existente != null ? existente.getCodigo() : sortearCodigo();

        LocalDateTime agora = LocalDateTime.now(relogio);
        String texto = ModeloContrato.preencher(
                locadora.getModeloContrato() != null ? locadora.getModeloContrato() : ModeloContrato.padrao(),
                valores(pedido, codigo, agora.toLocalDate(), endereco, cnh, rg));
        byte[] logo = null;
        if (locadora.getLogoTipo() != null) {
            logo = logos.findById(locadora.getId()).map(l -> l.getBytes()).orElse(null);
        }
        return new ParaGerar(texto, codigo, existente != null, agora, logo, locadora.getLogoTipo());
    }

    // Passo 3 da geração: trava, confere de novo e grava o PDF gerado fora da transação
    private void gravarGerado(UsuarioLogado cliente, Long pedidoId, ParaGerar p, byte[] pdf, String hash) {
        PedidoAluguel pedido = pedidoAprovadoDoCliente(cliente, pedidoId);
        ContratoLocacao contrato = contratos.travarPorPedido(pedidoId).orElse(null);
        if (contrato != null && completo(contrato)) {
            throw new RegraNegocioException(JA_COMPLETO);
        }
        // O código está impresso no PDF: se o contrato surgiu (ou foi trocado) no meio, este PDF não vale
        if (p.contratoExistia() != (contrato != null)
                || (contrato != null && !contrato.getCodigo().equals(p.codigo()))) {
            throw new ConflitoException(CONFLITO);
        }
        if (contrato == null) {
            contrato = new ContratoLocacao(pedido, pedido.getLocadora().getId(), p.codigo());
        }
        LocalDateTime agora = p.agora();

        contrato.setPdfGerado(pdf);
        contrato.setHashGerado(hash);
        contrato.setGeradoEm(agora);
        contrato.setSituacao(SituacaoContrato.AGUARDANDO_CLIENTE);
        contrato.setPdfCliente(null);
        contrato.setHashCliente(null);
        contrato.setClienteEnviouEm(null);
        contrato.setConferidoPorCodigo(false);
        Cliente c = pedido.getCliente();
        contrato.setClienteNome(c.getNome());
        contrato.setClienteCpf(c.getCpf());
        gravar(contrato);
    }

    // Pedido do cliente (outro dono é 404) e aprovado
    private PedidoAluguel pedidoAprovadoDoCliente(UsuarioLogado cliente, Long pedidoId) {
        PedidoAluguel pedido = pedidos.findByIdAndClienteId(pedidoId, cliente.usuarioId())
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
        if (pedido.getStatus() != StatusPedido.APROVADO) {
            throw new RegraNegocioException("O contrato só pode ser gerado depois que o pedido for aprovado");
        }
        exigirContratoOuExistente(pedido);
        return pedido;
    }

    // ---------- versões assinadas ----------

    /** O cliente envia o PDF que assinou no gov.br; pode reenviar enquanto a locadora não assinou. */
    public PedidoResponse enviarDoCliente(UsuarioLogado cliente, Long pedidoId, MultipartFile arquivo) {
        Anterior gerado = leitura.execute(status -> {
            ContratoLocacao c = contratoParaOCliente(cliente, pedidoId, contratos.findByPedidoId(pedidoId));
            return new Anterior(c.getPdfGerado(), c.getHashGerado(), c.getCodigo());
        });
        // Fora de transação: ler o PDF, contar as assinaturas e comparar com o gerado
        byte[] pdf = pdfValido(arquivo);
        if (LeitorAssinaturas.contar(pdf) < 1) {
            throw new RegraNegocioException("Este contrato ainda não foi assinado");
        }
        Conferencia conferencia = conferir(pdf, gerado.pdf(), gerado.codigo());
        String hash = sha256(pdf);
        return gravacao.execute(status -> {
            ContratoLocacao contrato = contratoParaOCliente(cliente, pedidoId, contratos.travarPorPedido(pedidoId));
            exigirMesmaVersao(gerado, contrato.getHashGerado(), contrato.getCodigo());
            contrato.setPdfCliente(pdf);
            contrato.setHashCliente(hash);
            contrato.setClienteEnviouEm(LocalDateTime.now(relogio));
            contrato.setConferidoPorCodigo(conferencia == Conferencia.POR_CODIGO);
            contrato.setSituacao(SituacaoContrato.ASSINADO_CLIENTE);
            contratos.save(contrato);
            return PedidoResponse.paraCliente(contrato.getPedido(), ResumoContrato.de(contrato));
        });
    }

    // Regras do envio do cliente, conferidas na leitura (passo 1) e de novo com a linha travada (passo 3)
    private ContratoLocacao contratoParaOCliente(UsuarioLogado cliente, Long pedidoId,
            Optional<ContratoLocacao> encontrado) {
        PedidoAluguel pedido = pedidos.findByIdAndClienteId(pedidoId, cliente.usuarioId())
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
        ContratoLocacao contrato = encontrado.orElse(null);
        if (contrato != null && completo(contrato)) {
            throw new RegraNegocioException(JA_COMPLETO);
        }
        exigirAprovado(pedido);
        if (contrato == null && !pedido.getLocadora().isExigirContrato()) {
            throw new RegraNegocioException(SEM_CONTRATO);
        }
        if (contrato == null || contrato.getPdfGerado() == null) {
            throw new RegraNegocioException("Gere o contrato antes de enviar a versão assinada");
        }
        return contrato;
    }

    /** A equipe envia a versão com a assinatura do cliente e a da locadora: o contrato fica completo. */
    public PedidoResponse enviarDaEquipe(UsuarioLogado equipe, Long pedidoId, MultipartFile arquivo) {
        Anterior doCliente = leitura.execute(status -> {
            ContratoLocacao c = contratoParaAEquipe(equipe, pedidoId, contratos.findByPedidoId(pedidoId));
            return new Anterior(c.getPdfCliente(), c.getHashCliente(), c.getCodigo());
        });
        // Fora de transação: ler o PDF, contar as assinaturas e comparar com a versão do cliente
        byte[] pdf = pdfValido(arquivo);
        if (LeitorAssinaturas.contar(pdf) < 2) {
            throw new RegraNegocioException("O contrato precisa ter a assinatura do cliente e a da locadora");
        }
        Conferencia conferencia = conferir(pdf, doCliente.pdf(), doCliente.codigo());
        String hash = sha256(pdf);
        return gravacao.execute(status -> {
            ContratoLocacao contrato = contratoParaAEquipe(equipe, pedidoId, contratos.travarPorPedido(pedidoId));
            exigirMesmaVersao(doCliente, contrato.getHashCliente(), contrato.getCodigo());
            PedidoAluguel pedido = contrato.getPedido();
            contrato.setPdfFinal(pdf);
            contrato.setHashFinal(hash);
            contrato.setFinalEnviadoEm(LocalDateTime.now(relogio));
            contrato.setFinalEnviadoPorId(equipe.usuarioId());
            if (conferencia == Conferencia.POR_CODIGO) {
                contrato.setConferidoPorCodigo(true);
            }
            contrato.setSituacao(SituacaoContrato.COMPLETO);
            completar(contrato, pedido);
            contratos.save(contrato);
            return PedidoResponse.paraEquipe(pedido, ResumoContrato.de(contrato));
        });
    }

    // Regras do envio da equipe, conferidas na leitura (passo 1) e de novo com a linha travada (passo 3)
    private ContratoLocacao contratoParaAEquipe(UsuarioLogado equipe, Long pedidoId,
            Optional<ContratoLocacao> encontrado) {
        PedidoAluguel pedido = daLocadora(equipe, pedidoId);
        ContratoLocacao contrato = encontrado.filter(c -> c.getLocadoraId().equals(equipe.locadoraId())).orElse(null);
        if (contrato != null && completo(contrato)) {
            throw new RegraNegocioException(JA_COMPLETO);
        }
        exigirAprovado(pedido);
        if (contrato == null && !pedido.getLocadora().isExigirContrato()) {
            throw new RegraNegocioException(SEM_CONTRATO);
        }
        if (contrato == null || contrato.getSituacao() != SituacaoContrato.ASSINADO_CLIENTE) {
            throw new RegraNegocioException("O cliente ainda não enviou o contrato assinado");
        }
        return contrato;
    }

    // A versão comparada fora da transação tem que ser a mesma que está no banco agora
    private static void exigirMesmaVersao(Anterior conferida, String hashAtual, String codigoAtual) {
        if (!Objects.equals(conferida.hash(), hashAtual) || !conferida.codigo().equals(codigoAtual)) {
            throw new ConflitoException(CONFLITO);
        }
    }

    /** Cliente que não consegue usar o gov.br: a equipe registra que o contrato foi assinado no papel. */
    @Transactional
    public PedidoResponse marcarBalcao(UsuarioLogado equipe, Long pedidoId) {
        PedidoAluguel pedido = daLocadora(equipe, pedidoId);
        ContratoLocacao contrato = contratos.travarPorPedido(pedidoId)
                .filter(c -> c.getLocadoraId().equals(equipe.locadoraId())).orElse(null);
        if (contrato != null && completo(contrato)) {
            throw new RegraNegocioException(JA_COMPLETO);
        }
        exigirAprovado(pedido);
        if (contrato == null && !pedido.getLocadora().isExigirContrato()) {
            throw new RegraNegocioException(SEM_CONTRATO);
        }
        if (contrato == null) {
            contrato = new ContratoLocacao(pedido, equipe.locadoraId(), sortearCodigo());
        }
        contrato.setBalcaoPorId(equipe.usuarioId());
        contrato.setBalcaoEm(LocalDateTime.now(relogio));
        contrato.setSituacao(SituacaoContrato.ASSINADO_BALCAO);
        completar(contrato, pedido);
        gravar(contrato);
        return PedidoResponse.paraEquipe(pedido, ResumoContrato.de(contrato));
    }

    // ---------- download ----------

    /** O cliente só baixa o contrato completo dos pedidos dele. */
    @Transactional(readOnly = true)
    public byte[] baixarDoCliente(UsuarioLogado cliente, Long pedidoId) {
        pedidos.findByIdAndClienteId(pedidoId, cliente.usuarioId())
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
        return contratos.findByPedidoId(pedidoId)
                .filter(c -> c.getSituacao() == SituacaoContrato.COMPLETO && c.getPdfFinal() != null)
                .map(ContratoLocacao::getPdfFinal)
                .orElseThrow(() -> new NaoEncontradoException("O contrato ainda não está completo"));
    }

    /** A equipe baixa a versão do cliente (para assinar) ou a final, só da própria locadora. */
    @Transactional(readOnly = true)
    public byte[] baixarDaEquipe(UsuarioLogado equipe, Long pedidoId, String versao) {
        boolean final_ = "final".equals(versao);
        if (!final_ && !"cliente".equals(versao)) {
            throw new RegraNegocioException("Versão inválida: " + versao);
        }
        daLocadora(equipe, pedidoId);
        ContratoLocacao contrato = contratos.findByLocadoraIdAndPedidoId(equipe.locadoraId(), pedidoId)
                .orElseThrow(() -> new NaoEncontradoException("Contrato não encontrado"));
        byte[] pdf = final_ ? contrato.getPdfFinal() : contrato.getPdfCliente();
        if (pdf == null) {
            throw new NaoEncontradoException("Contrato não encontrado");
        }
        return pdf;
    }

    // ---------- ciclo de vida: cancelamento, devolução e busca ----------

    /**
     * Pedido cancelado (pelo cliente, pela equipe ou ao desativar o carro). Contrato incompleto é apagado,
     * porque os PDFs têm endereço, CNH e RG e não servem de prova; o assinado fica guardado 5 anos.
     */
    @Transactional
    public void aoCancelar(PedidoAluguel pedido) {
        contratos.apagarDosPedidos(Set.of(pedido.getId()), INCOMPLETOS);
        contratos.guardarAte(pedido.getId(), ASSINADOS, LocalDate.now(relogio).plus(GUARDA));
    }

    /**
     * Carro retirado: um contrato incompleto (só possível se a locadora deixou de exigir no meio do caminho)
     * não tem mais como ser completado e é apagado.
     */
    @Transactional
    public void aoRetirar(PedidoAluguel pedido) {
        contratos.apagarDosPedidos(Set.of(pedido.getId()), INCOMPLETOS);
    }

    /** Carro devolvido: o incompleto é apagado; o assinado fica guardado 5 anos a partir da devolução real. */
    @Transactional
    public void aoDevolver(PedidoAluguel pedido) {
        contratos.apagarDosPedidos(Set.of(pedido.getId()), INCOMPLETOS);
        contratos.guardarAte(pedido.getId(), ASSINADOS, pedido.getDevolucaoReal().toLocalDate().plus(GUARDA));
    }

    /**
     * Exclusão da conta: os pedidos com contrato assinado ficam, sem o cliente, para a locadora achar numa
     * disputa (o nome e o CPF já estão copiados no contrato). Os outros pedidos e os contratos deles são apagados.
     */
    @Transactional
    public void aoExcluirConta(List<PedidoAluguel> doCliente) {
        Map<Long, ResumoContrato> porPedido = contratos.resumosPorPedido(
                doCliente.stream().map(PedidoAluguel::getId).toList());
        List<PedidoAluguel> apagar = new ArrayList<>();
        for (PedidoAluguel pedido : doCliente) {
            ResumoContrato contrato = porPedido.get(pedido.getId());
            if (contrato != null && ASSINADOS.contains(contrato.situacao())) {
                pedido.setCliente(null);
                // Contrato assinado antes de existir a data de guarda: conta da devolução real ou da prevista
                LocalDateTime base = pedido.getDevolucaoReal() != null
                        ? pedido.getDevolucaoReal() : pedido.getDevolucao();
                contratos.guardarAteSeVazio(pedido.getId(), base.toLocalDate().plus(GUARDA));
            } else {
                apagar.add(pedido);
            }
        }
        if (!apagar.isEmpty()) {
            contratos.apagarTodosDosPedidos(apagar.stream().map(PedidoAluguel::getId).toList());
            pedidos.deleteAll(apagar);
        }
    }

    /**
     * Contratos assinados da locadora. A busca casa com o número do pedido ou o CPF (exatos, só dígitos),
     * com parte do nome ou com a placa, sem diferenciar maiúscula.
     */
    @Transactional(readOnly = true)
    public Page<ContratoResumoResponse> buscar(UsuarioLogado equipe, String busca, int page) {
        String termo = busca == null ? "" : busca.trim();
        String digitos = termo.replaceAll("\\D", "");
        Long pedidoId = termo.matches("\\d{1,18}") ? Long.valueOf(termo) : -1L;
        String nome = "%" + termo.toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String placa = termo.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        return contratos.buscar(equipe.locadoraId(), ASSINADOS, termo.isEmpty(), pedidoId, digitos, nome, placa,
                PageRequest.of(Math.max(page, 0), TAMANHO_PAGINA_BUSCA));
    }

    // ---------- apoio das assinaturas ----------

    /**
     * Grava já mandando ao banco. Linha existente está travada (travarPorPedido); a primeira linha de um
     * pedido não tem o que travar, e duas criações ao mesmo tempo esbarram no UNIQUE(pedido_id): vira 409.
     */
    private void gravar(ContratoLocacao contrato) {
        try {
            contratos.saveAndFlush(contrato);
        } catch (DataIntegrityViolationException e) {
            throw new ConflitoException(CONFLITO);
        }
    }

    private static boolean completo(ContratoLocacao c) {
        return c.getSituacao() == SituacaoContrato.COMPLETO || c.getSituacao() == SituacaoContrato.ASSINADO_BALCAO
                || c.getHashFinal() != null;
    }

    // Sem exigir contrato, só segue quem já tem um (a locadora desligou a exigência no meio do caminho)
    private void exigirContratoOuExistente(PedidoAluguel pedido) {
        if (!pedido.getLocadora().isExigirContrato() && !contratos.existsByPedidoId(pedido.getId())) {
            throw new RegraNegocioException(SEM_CONTRATO);
        }
    }

    private static void exigirAprovado(PedidoAluguel pedido) {
        if (pedido.getStatus() != StatusPedido.APROVADO) {
            throw new RegraNegocioException(SO_APROVADO);
        }
    }

    private PedidoAluguel daLocadora(UsuarioLogado equipe, Long pedidoId) {
        return pedidos.findByIdAndLocadoraId(pedidoId, equipe.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
    }

    // Decisões 11 e 12: guarda nome e CPF para a busca e apaga os PDFs intermediários (ficam os hashes)
    private static void completar(ContratoLocacao contrato, PedidoAluguel pedido) {
        Cliente c = pedido.getCliente();
        if (c != null) {
            contrato.setClienteNome(c.getNome());
            contrato.setClienteCpf(c.getCpf());
        }
        contrato.setPdfGerado(null);
        contrato.setPdfCliente(null);
    }

    private static Conferencia conferir(byte[] assinado, byte[] anterior, String codigo) {
        Conferencia conferencia = LeitorAssinaturas.ehVersaoDe(assinado, anterior, codigo);
        if (conferencia == Conferencia.NAO_CONFERE) {
            throw new RegraNegocioException(NAO_CONFERE);
        }
        return conferencia;
    }

    // Tamanho primeiro (barato), depois o tipo pelos bytes iniciais %PDF-
    private static byte[] pdfValido(MultipartFile arquivo) {
        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new RegraNegocioException(GRANDE_DEMAIS);
        }
        byte[] bytes;
        try {
            bytes = arquivo.getBytes();
        } catch (IOException e) {
            throw new RegraNegocioException(LeitorAssinaturas.NAO_E_PDF);
        }
        if (!LeitorAssinaturas.ehPdf(bytes)) {
            throw new RegraNegocioException(LeitorAssinaturas.NAO_E_PDF);
        }
        return bytes;
    }

    public static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private String sortearCodigo() {
        while (true) {
            StringBuilder sb = new StringBuilder(TAMANHO_CODIGO);
            for (int i = 0; i < TAMANHO_CODIGO; i++) {
                sb.append(ALFABETO.charAt(sorteio.nextInt(ALFABETO.length())));
            }
            if (!contratos.existsByCodigo(sb.toString())) {
                return sb.toString();
            }
        }
    }

    private static Map<String, String> valores(PedidoAluguel p, String codigo, LocalDate hoje,
            String endereco, String cnh, String rg) {
        Locadora l = p.getLocadora();
        Automovel a = p.getAutomovel();
        Cliente c = p.getCliente();
        Map<String, String> v = new HashMap<>();
        v.put("locadora.nome", l.getNome());
        v.put("locadora.cnpj", l.getCnpj());
        v.put("locadora.endereco", l.getEndereco());
        v.put("locadora.regras", l.getRegrasAluguel());
        v.put("carro.marca", a.getMarca());
        v.put("carro.modelo", a.getModelo());
        v.put("carro.ano", a.getAno() == null ? null : a.getAno().toString());
        v.put("carro.cor", a.getCor());
        v.put("carro.placa", a.getPlaca());
        v.put("carro.numeroFrota", a.getNumeroFrota() == null ? null : a.getNumeroFrota().toString());
        v.put("pedido.numero", p.getId().toString());
        v.put("pedido.retirada", p.getRetirada().format(DATA_HORA));
        v.put("pedido.devolucao", p.getDevolucao().format(DATA_HORA));
        v.put("pedido.diarias", p.getQuantidadeDiarias().toString());
        v.put("pedido.valorDiaria", dinheiro(p.getValorDiaria()));
        // Subtotal (diárias × diária), desconto e adicionais, para a conta fechar no papel:
        // subtotal − desconto + adicionais = total
        v.put("pedido.subtotal", dinheiro(subtotalDe(p)));
        v.put("pedido.desconto", textoDoDesconto(p));
        v.put("pedido.adicionais", textoDosAdicionais(p));
        v.put("pedido.total", dinheiro(p.getValorTotal()));
        v.put("pedido.caucao", dinheiro(a.getCaucao()));
        v.put("pedido.itensIncluidos", a.getItensIncluidos() == null ? null : String.join(", ", a.getItensIncluidos()));
        // As regras gravadas no pedido, e não as atuais da locadora
        v.putAll(RegrasDoAluguel.doPedido(p).camposDoContrato());
        v.put("cliente.nome", c.getNome());
        v.put("cliente.cpf", cpf(c.getCpf()));
        v.put("cliente.endereco", endereco);
        v.put("cliente.cnh", cnh);
        v.put("cliente.rg", rg);
        v.put("contrato.codigo", codigo);
        v.put("contrato.data", hoje.format(DATA));
        return v;
    }

    // O total sem o desconto e sem os adicionais (diárias × diária)
    static BigDecimal subtotalDe(PedidoAluguel p) {
        BigDecimal subtotal = p.getValorTotal();
        if (p.getValorDesconto() != null) {
            subtotal = subtotal.add(p.getValorDesconto());
        }
        if (p.getValorAdicionais() != null) {
            subtotal = subtotal.subtract(p.getValorAdicionais());
        }
        return subtotal;
    }

    // "Cadeirinha infantil (R$ 75,00); Motorista extra (R$ 50,00)", com o retrato gravado no pedido, ou "nenhum"
    static String textoDosAdicionais(PedidoAluguel p) {
        if (p.getAdicionais().isEmpty()) {
            return "nenhum";
        }
        return p.getAdicionais().stream()
                .map(a -> a.getNome() + " (" + dinheiro(a.getValorTotal()) + ")")
                .collect(Collectors.joining("; "));
    }

    // "Desconto de 10% (7 diárias ou mais): R$ 90,30" (a mesma frase do front) ou "Sem desconto"
    static String textoDoDesconto(PedidoAluguel p) {
        if (p.getDescontoPct() <= 0 || p.getValorDesconto() == null || p.getValorDesconto().signum() <= 0) {
            return "Sem desconto";
        }
        String faixa = p.getFaixaDescontoDias() == null ? "" : " (" + p.getFaixaDescontoDias() + " diárias ou mais)";
        return "Desconto de " + p.getDescontoPct() + "%" + faixa + ": " + dinheiro(p.getValorDesconto());
    }

    private static String dinheiro(BigDecimal valor) {
        if (valor == null) {
            return null;
        }
        DecimalFormat f = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")));
        return "R$ " + f.format(valor);
    }

    private static String cpf(String cpf) {
        if (cpf == null || cpf.length() != 11) {
            return cpf;
        }
        return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);
    }
}

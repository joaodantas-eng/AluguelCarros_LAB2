package br.pucminas.aluguelcarros.vistoria;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.midia.ArquivoDeImagem;
import br.pucminas.aluguelcarros.midia.MidiaService;
import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/**
 * Vistoria com fotos na retirada e na devolução. A equipe envia e apaga (dentro das regras); o cliente dono do
 * pedido só vê. Tudo isolado pela locadora do token e, no cliente, pelo dono do pedido: outro dono é 404.
 */
@Service
public class VistoriaService {

    static final int MAXIMO_FOTOS_POR_MOMENTO = 12;
    static final Duration PRAZO_APAGAR_DEVOLUCAO = Duration.ofHours(48);
    static final String VISTORIA_FECHADA = "A vistoria deste pedido já está fechada: as fotos só podem ser enviadas "
            + "até 48 horas depois de registrar a devolução.";
    static final String FOTO_FIXA = "Esta foto já faz parte da vistoria e não pode ser apagada";
    static final String MOMENTO_INVALIDO = "Escolha se a foto é da retirada ou da devolução";

    private static final Set<StatusPedido> COM_RETIRADA = Set.of(StatusPedido.RETIRADO, StatusPedido.DEVOLVIDO);

    private final FotoVistoriaRepository fotos;
    private final PedidoRepository pedidos;
    private final FuncionarioRepository funcionarios;
    private final Clock relogio;
    private final TransactionTemplate transacao;

    public VistoriaService(FotoVistoriaRepository fotos, PedidoRepository pedidos, FuncionarioRepository funcionarios,
            Clock relogio, PlatformTransactionManager transacoes) {
        this.fotos = fotos;
        this.pedidos = pedidos;
        this.funcionarios = funcionarios;
        this.relogio = relogio;
        this.transacao = new TransactionTemplate(transacoes);
    }

    // ---------- equipe ----------

    @Transactional(readOnly = true)
    public VistoriaResponse vistoriaDaEquipe(UsuarioLogado equipe, Long pedidoId) {
        return vistoria(pedidos.findByIdAndLocadoraId(pedidoId, equipe.locadoraId())
                .orElseThrow(VistoriaService::pedidoNaoEncontrado));
    }

    @Transactional(readOnly = true)
    public ArquivoDeImagem fotoDaEquipe(UsuarioLogado equipe, Long pedidoId, Long fotoId) {
        return fotos.findByIdAndPedidoIdAndPedidoLocadoraId(fotoId, pedidoId, equipe.locadoraId())
                .map(f -> new ArquivoDeImagem(f.getTipo(), f.getBytes()))
                .orElseThrow(VistoriaService::fotoNaoEncontrada);
    }

    // A foto é conferida e reduzida antes da transação: o pedido só fica travado (e a conexão presa) para gravar
    public FotoVistoriaResponse adicionar(UsuarioLogado equipe, Long pedidoId, String momentoInformado,
            MultipartFile arquivo) {
        // Pedido da locadora (404), momento e estado conferidos antes, sem travar: não decodifica a foto à toa
        exigirMomentoAceito(pedidos.findByIdAndLocadoraId(pedidoId, equipe.locadoraId())
                .orElseThrow(VistoriaService::pedidoNaoEncontrado), momento(momentoInformado));
        MidiaService.FotoPreparada foto = MidiaService.fotoPreparada(arquivo);
        return transacao.execute(status -> {
            PedidoAluguel pedido = pedidoTravado(equipe, pedidoId);
            MomentoVistoria momento = momento(momentoInformado);
            // De novo com o pedido travado: o estado pode ter mudado enquanto a foto era reduzida
            exigirMomentoAceito(pedido, momento);
            // Com o pedido travado, dois envios ao mesmo tempo não passam do limite nem repetem a ordem
            long quantas = fotos.countByPedidoIdAndMomento(pedidoId, momento);
            if (quantas >= MAXIMO_FOTOS_POR_MOMENTO) {
                throw new RegraNegocioException(
                        "Cada momento da vistoria pode ter no máximo " + MAXIMO_FOTOS_POR_MOMENTO + " fotos");
            }
            Funcionario quem = funcionarios.findByIdAndLocadoraId(equipe.usuarioId(), equipe.locadoraId())
                    .orElseThrow(() -> new NaoEncontradoException("Funcionário não encontrado"));
            FotoVistoria nova = fotos.save(new FotoVistoria(pedido, momento, (int) quantas, foto.tipo(), foto.bytes(),
                    LocalDateTime.now(relogio), quem));
            return resposta(nova.getId(), nova.getMomento(), nova.getOrdem(), nova.getCriadaEm());
        });
    }

    @Transactional
    public void apagar(UsuarioLogado equipe, Long pedidoId, Long fotoId) {
        PedidoAluguel pedido = pedidoTravado(equipe, pedidoId);
        FotoVistoriaRepository.Situacao foto = fotos.situacaoNoPedido(fotoId, pedidoId)
                .orElseThrow(VistoriaService::fotoNaoEncontrada);
        if (!podeApagar(pedido, foto.getMomento(), LocalDateTime.now(relogio))) {
            throw new RegraNegocioException(FOTO_FIXA);
        }
        fotos.apagarDoPedido(fotoId, pedidoId);
        // As que sobraram no momento voltam a ocupar 0..n-1, sem buracos
        List<Long> restantes = fotos.idsDoMomento(pedidoId, foto.getMomento());
        for (int ordem = 0; ordem < restantes.size(); ordem++) {
            fotos.mudarOrdem(restantes.get(ordem), ordem);
        }
    }

    /**
     * A foto da retirada pode ser apagada enquanto o carro está RETIRADO; depois da devolução, ela e a da devolução
     * podem ser apagadas até 48 horas depois de registrada a devolução no sistema (o próprio instante do limite ainda
     * vale). Depois disso a vistoria fica fixa. O prazo não conta da devolução real, que é digitada e pode ser
     * corrigida pelo dono: corrigir não reabre nada. Pedido devolvido antes de existir a hora do registro já tem a
     * vistoria fixa.
     */
    static boolean podeApagar(PedidoAluguel pedido, MomentoVistoria momento, LocalDateTime agora) {
        if (momento == MomentoVistoria.RETIRADA && pedido.getStatus() == StatusPedido.RETIRADO) {
            return true;
        }
        LocalDateTime limite = limiteDevolucao(pedido);
        return pedido.getStatus() == StatusPedido.DEVOLVIDO && limite != null && !agora.isAfter(limite);
    }

    // ---------- cliente ----------

    @Transactional(readOnly = true)
    public VistoriaResponse vistoriaDoCliente(UsuarioLogado cliente, Long pedidoId) {
        return vistoria(pedidoDoCliente(cliente, pedidoId));
    }

    @Transactional(readOnly = true)
    public ArquivoDeImagem fotoDoCliente(UsuarioLogado cliente, Long pedidoId, Long fotoId) {
        pedidoDoCliente(cliente, pedidoId);
        return fotos.findByIdAndPedidoIdAndPedidoClienteId(fotoId, pedidoId, cliente.usuarioId())
                .map(f -> new ArquivoDeImagem(f.getTipo(), f.getBytes()))
                .orElseThrow(VistoriaService::fotoNaoEncontrada);
    }

    // ---------- apoio ----------

    private VistoriaResponse vistoria(PedidoAluguel pedido) {
        List<FotoVistoriaResponse> lista = fotos.resumosDoPedido(pedido.getId()).stream()
                .map(f -> resposta(f.getId(), f.getMomento(), f.getOrdem(), f.getCriadaEm()))
                // Retirada antes da devolução (a ordem do enum), depois a posição
                .sorted(Comparator.comparing(FotoVistoriaResponse::momento)
                        .thenComparingInt(FotoVistoriaResponse::ordem)
                        .thenComparing(FotoVistoriaResponse::id))
                .toList();
        return new VistoriaResponse(pedido.getId(), pedido.getStatus(), pedido.getDevolucaoReal(),
                limiteDevolucao(pedido), lista);
    }

    private static LocalDateTime limiteDevolucao(PedidoAluguel pedido) {
        LocalDateTime registro = pedido.getDevolucaoRegistradaEm();
        return registro == null ? null : registro.plus(PRAZO_APAGAR_DEVOLUCAO);
    }

    private static FotoVistoriaResponse resposta(Long id, MomentoVistoria momento, int ordem, LocalDateTime criadaEm) {
        return new FotoVistoriaResponse(id, momento, ordem, criadaEm);
    }

    private void exigirMomentoAceito(PedidoAluguel pedido, MomentoVistoria momento) {
        if (momento == MomentoVistoria.RETIRADA && !COM_RETIRADA.contains(pedido.getStatus())) {
            throw new RegraNegocioException("As fotos da retirada só são aceitas com o carro retirado ou devolvido");
        }
        if (momento == MomentoVistoria.DEVOLUCAO && pedido.getStatus() != StatusPedido.DEVOLVIDO) {
            throw new RegraNegocioException("As fotos da devolução só são aceitas depois de registrar a devolução");
        }
        // Pedido devolvido: a vistoria fecha no mesmo limite em que as fotos deixam de poder ser apagadas
        if (pedido.getStatus() == StatusPedido.DEVOLVIDO) {
            LocalDateTime limite = limiteDevolucao(pedido);
            if (limite == null || LocalDateTime.now(relogio).isAfter(limite)) {
                throw new RegraNegocioException(VISTORIA_FECHADA);
            }
        }
    }

    private static MomentoVistoria momento(String informado) {
        if (informado == null) {
            throw new RegraNegocioException(MOMENTO_INVALIDO);
        }
        try {
            return MomentoVistoria.valueOf(informado.trim());
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException(MOMENTO_INVALIDO);
        }
    }

    // Pedido da locadora do token com a linha travada até o fim da transação (outra locadora: 404)
    private PedidoAluguel pedidoTravado(UsuarioLogado equipe, Long pedidoId) {
        return pedidos.travarDaLocadora(pedidoId, equipe.locadoraId())
                .orElseThrow(VistoriaService::pedidoNaoEncontrado);
    }

    // Pedido do cliente logado, na locadora do token; de outro cliente é 404
    private PedidoAluguel pedidoDoCliente(UsuarioLogado cliente, Long pedidoId) {
        return pedidos.findByIdAndClienteId(pedidoId, cliente.usuarioId())
                .filter(p -> p.getLocadora().getId().equals(cliente.locadoraId()))
                .orElseThrow(VistoriaService::pedidoNaoEncontrado);
    }

    private static NaoEncontradoException pedidoNaoEncontrado() {
        return new NaoEncontradoException("Pedido não encontrado");
    }

    private static NaoEncontradoException fotoNaoEncontrada() {
        return new NaoEncontradoException("Foto não encontrada");
    }
}

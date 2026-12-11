package br.pucminas.aluguelcarros.locadora;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.BloqueioAutomovel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.regras.RegrasAluguel;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.BloqueioRepository;
import br.pucminas.aluguelcarros.repository.FuncionarioRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/**
 * Bloqueio do carro por datas (dono e atendente). O bloqueio entra na ocupação do carro
 * (VitrineService.ocupacoesDo), que a vitrine e a criação de pedidos já usam.
 */
@Service
public class BloqueioService {

    static final String COBRE_ALUGUEL = "Já existe aluguel nessas datas. Cancele ou mude o pedido antes de bloquear.";
    private static final int MOTIVO_MINIMO = 3;
    private static final int MOTIVO_MAXIMO = 80;
    // Pedidos que um bloqueio não pode cobrir
    private static final Set<StatusPedido> ATIVOS =
            EnumSet.of(StatusPedido.EM_ANALISE, StatusPedido.APROVADO, StatusPedido.RETIRADO);

    private final BloqueioRepository bloqueios;
    private final AutomovelRepository automoveis;
    private final PedidoRepository pedidos;
    private final FuncionarioRepository funcionarios;
    private final Clock relogio;

    public BloqueioService(BloqueioRepository bloqueios, AutomovelRepository automoveis, PedidoRepository pedidos,
            FuncionarioRepository funcionarios, Clock relogio) {
        this.bloqueios = bloqueios;
        this.automoveis = automoveis;
        this.pedidos = pedidos;
        this.funcionarios = funcionarios;
        this.relogio = relogio;
    }

    /** Bloqueios que ainda não terminaram, do mais próximo ao mais distante. */
    @Transactional(readOnly = true)
    public List<BloqueioResponse> listar(UsuarioLogado logado, Long automovelId) {
        Automovel carro = carroDaLocadora(logado, automovelId);
        return bloqueios.findByAutomovelIdAndFimAfterOrderByInicioAsc(carro.getId(), LocalDateTime.now(relogio))
                .stream().map(BloqueioResponse::de).toList();
    }

    @Transactional
    public BloqueioResponse criar(UsuarioLogado logado, Long automovelId, BloqueioRequest dados) {
        // Primeiro o carro (404 se for de outra locadora), depois o corpo.
        // Mesma trava do pedido (DisponibilidadeService.reservar): um pedido e um bloqueio
        // simultâneos no mesmo carro esperam um pelo outro, e o segundo enxerga o primeiro
        Automovel carro = automoveis.travarPorId(automovelId)
                .filter(a -> a.getLocadora().getId().equals(logado.locadoraId()))
                .orElseThrow(() -> new NaoEncontradoException("Carro não encontrado"));
        if (dados.inicio() == null) {
            throw new RegraNegocioException("Informe a data inicial");
        }
        if (dados.fim() == null) {
            throw new RegraNegocioException("Informe a data final");
        }
        String motivo = dados.motivo() == null ? "" : dados.motivo().trim();
        if (motivo.length() < MOTIVO_MINIMO || motivo.length() > MOTIVO_MAXIMO) {
            throw new RegraNegocioException("O motivo precisa ter de 3 a 80 caracteres");
        }
        if (!dados.fim().isAfter(dados.inicio())) {
            throw new RegraNegocioException("A data final precisa ser depois da inicial");
        }
        boolean cobre = pedidos.findByAutomovelIdAndStatusIn(carro.getId(), ATIVOS).stream()
                .anyMatch(p -> RegrasAluguel.bloqueioCobre(dados.inicio(), dados.fim(), p));
        if (cobre) {
            throw new RegraNegocioException(COBRE_ALUGUEL);
        }
        BloqueioAutomovel bloqueio = new BloqueioAutomovel(carro, dados.inicio(), dados.fim(), motivo,
                LocalDateTime.now(relogio), funcionarios.getReferenceById(logado.usuarioId()));
        return BloqueioResponse.de(bloqueios.save(bloqueio));
    }

    @Transactional
    public void remover(UsuarioLogado logado, Long automovelId, Long bloqueioId) {
        Automovel carro = carroDaLocadora(logado, automovelId);
        BloqueioAutomovel bloqueio = bloqueios.findByIdAndAutomovelId(bloqueioId, carro.getId())
                .orElseThrow(() -> new NaoEncontradoException("Bloqueio não encontrado"));
        bloqueios.delete(bloqueio);
    }

    // Carro de outra locadora responde 404, igual a um id que não existe
    private Automovel carroDaLocadora(UsuarioLogado logado, Long id) {
        return automoveis.findByIdAndLocadoraId(id, logado.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Carro não encontrado"));
    }
}

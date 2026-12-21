package br.pucminas.aluguelcarros.cliente;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.contrato.ContratoRepository;
import br.pucminas.aluguelcarros.contrato.ContratoService;
import br.pucminas.aluguelcarros.contrato.ResumoContrato;
import br.pucminas.aluguelcarros.dto.PedidoResponse;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.SituacaoCliente;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.pedido.DisponibilidadeService;
import br.pucminas.aluguelcarros.regras.Aprovacao;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Pedidos do cliente logado: criar, listar, alterar e cancelar (só os dele). */
@Service
public class PedidoClienteService {

    /** Quantos pedidos um cliente pode ter esperando resposta (EM_ANALISE) ao mesmo tempo. */
    public static final int MAXIMO_EM_ANALISE = 3;

    private final PedidoRepository pedidos;
    private final ClienteRepository clientes;
    private final DisponibilidadeService disponibilidade;
    private final ContratoRepository contratos;
    private final ContratoService contratoService;
    private final Clock relogio;

    @PersistenceContext
    private EntityManager entityManager;

    public PedidoClienteService(PedidoRepository pedidos, ClienteRepository clientes,
            DisponibilidadeService disponibilidade, ContratoRepository contratos, ContratoService contratoService,
            Clock relogio) {
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.disponibilidade = disponibilidade;
        this.contratos = contratos;
        this.contratoService = contratoService;
        this.relogio = relogio;
    }

    @Transactional
    public PedidoResponse criar(UsuarioLogado usuario, PedidoRequest dados) {
        Cliente cliente = clienteLogado(clientes, usuario);
        // Trava a linha do cliente antes de contar: dois pedidos dele ao mesmo tempo não furam o limite
        // refresh com trava: a situação (bloqueado) também é lida de novo, já com a linha travada
        entityManager.refresh(cliente, LockModeType.PESSIMISTIC_WRITE);
        if (cliente.getSituacao() == SituacaoCliente.BLOQUEADO) {
            throw new RegraNegocioException("Seu cadastro está bloqueado. Fale com a locadora pelo WhatsApp.");
        }
        // Só o pedido novo conta; alterar um que já está em análise não passa por aqui. O cliente é de uma só locadora
        if (pedidos.countByClienteIdAndStatus(cliente.getId(), StatusPedido.EM_ANALISE) >= MAXIMO_EM_ANALISE) {
            throw new RegraNegocioException("Você já tem " + MAXIMO_EM_ANALISE
                    + " pedidos esperando resposta nesta locadora. Aguarde a resposta antes de fazer outro.");
        }
        Locadora locadora = cliente.getLocadora();
        if (locadora.getRegrasAluguel() != null && !Boolean.TRUE.equals(dados.aceitouRegras())) {
            throw new RegraNegocioException("Aceite as regras de aluguel da locadora para enviar o pedido");
        }
        PedidoAluguel pedido = new PedidoAluguel();
        disponibilidade.reservar(pedido, usuario.locadoraId(), dados.automovelId(), dados.retirada(), dados.devolucao(),
                dados.adicionais() == null ? List.of() : dados.adicionais());
        pedido.setLocadora(locadora);
        // Retrato das regras do aluguel de agora: os extras e o contrato usam o que foi combinado no pedido
        pedido.retratarRegrasDe(locadora);
        pedido.setCliente(cliente);
        pedido.setObservacao(dados.observacao());
        if (Aprovacao.saiAprovado(locadora.getModoAprovacao(), cliente.getSituacao(),
                pedido.getAutomovel().isAprovacaoPropria())) {
            pedido.setStatus(StatusPedido.APROVADO);
            pedido.setParecer("Aprovado automaticamente: cliente já aprovado");
        } else {
            pedido.setStatus(StatusPedido.EM_ANALISE);
        }
        pedido.setCriadoEm(LocalDateTime.now(relogio));
        // Pedido novo ainda não tem linha de contrato
        return PedidoResponse.paraCliente(pedidos.save(pedido), null);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listar(UsuarioLogado usuario) {
        List<PedidoAluguel> lista = pedidos.findByClienteIdOrderByIdDesc(usuario.usuarioId());
        Map<Long, ResumoContrato> porPedido = contratos.resumosPorPedido(lista.stream().map(PedidoAluguel::getId).toList());
        return lista.stream()
                .map(p -> PedidoResponse.paraCliente(p, porPedido.get(p.getId())))
                .toList();
    }

    @Transactional
    public PedidoResponse alterar(UsuarioLogado usuario, Long id, PedidoRequest dados) {
        PedidoAluguel pedido = doCliente(usuario, id);
        if (!pedido.podeSerAlteradoPeloCliente()) {
            throw new RegraNegocioException("Só é possível modificar pedidos em análise");
        }
        // Sem a lista de adicionais (nulo), ficam os que já estão no pedido, com o preço gravado; com a lista,
        // cada adicional é conferido de novo
        disponibilidade.reservar(pedido, usuario.locadoraId(), dados.automovelId(), dados.retirada(), dados.devolucao(),
                dados.adicionais());
        pedido.setObservacao(dados.observacao());
        return PedidoResponse.paraCliente(pedido, contratos.resumoDoPedido(pedido.getId()).orElse(null));
    }

    @Transactional
    public PedidoResponse cancelar(UsuarioLogado usuario, Long id) {
        PedidoAluguel pedido = doCliente(usuario, id);
        if (!pedido.podeSerAlteradoPeloCliente()) {
            throw new RegraNegocioException("Só é possível cancelar pedidos em análise");
        }
        pedido.setStatus(StatusPedido.CANCELADO);
        contratoService.aoCancelar(pedido);
        return PedidoResponse.paraCliente(pedido, contratos.resumoDoPedido(pedido.getId()).orElse(null));
    }

    // O cliente pertence a uma só locadora, então filtrar pelo cliente já isola a locadora
    private PedidoAluguel doCliente(UsuarioLogado usuario, Long id) {
        return pedidos.findByIdAndClienteId(id, usuario.usuarioId())
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
    }

    static Cliente clienteLogado(ClienteRepository clientes, UsuarioLogado usuario) {
        return clientes.findByIdAndLocadoraId(usuario.usuarioId(), usuario.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Cliente não encontrado"));
    }
}

package br.pucminas.aluguelcarros.cliente;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.dto.PedidoResponse;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.pedido.DisponibilidadeService;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Pedidos do cliente logado: criar, listar, alterar e cancelar (só os dele). */
@Service
public class PedidoClienteService {

    private final PedidoRepository pedidos;
    private final ClienteRepository clientes;
    private final DisponibilidadeService disponibilidade;
    private final Clock relogio;

    public PedidoClienteService(PedidoRepository pedidos, ClienteRepository clientes,
            DisponibilidadeService disponibilidade, Clock relogio) {
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.disponibilidade = disponibilidade;
        this.relogio = relogio;
    }

    @Transactional
    public PedidoResponse criar(UsuarioLogado usuario, PedidoRequest dados) {
        Cliente cliente = clienteLogado(clientes, usuario);
        PedidoAluguel pedido = new PedidoAluguel();
        disponibilidade.reservar(pedido, usuario.locadoraId(), dados.automovelId(), dados.retirada(), dados.devolucao());
        pedido.setLocadora(cliente.getLocadora());
        pedido.setCliente(cliente);
        pedido.setObservacao(dados.observacao());
        pedido.setStatus(StatusPedido.EM_ANALISE);
        pedido.setCriadoEm(LocalDateTime.now(relogio));
        return PedidoResponse.paraCliente(pedidos.save(pedido));
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listar(UsuarioLogado usuario) {
        return pedidos.findByClienteIdOrderByIdDesc(usuario.usuarioId()).stream()
                .map(PedidoResponse::paraCliente)
                .toList();
    }

    @Transactional
    public PedidoResponse alterar(UsuarioLogado usuario, Long id, PedidoRequest dados) {
        PedidoAluguel pedido = doCliente(usuario, id);
        if (!pedido.podeSerAlteradoPeloCliente()) {
            throw new RegraNegocioException("Só é possível modificar pedidos em análise");
        }
        disponibilidade.reservar(pedido, usuario.locadoraId(), dados.automovelId(), dados.retirada(), dados.devolucao());
        pedido.setObservacao(dados.observacao());
        return PedidoResponse.paraCliente(pedido);
    }

    @Transactional
    public PedidoResponse cancelar(UsuarioLogado usuario, Long id) {
        PedidoAluguel pedido = doCliente(usuario, id);
        if (!pedido.podeSerAlteradoPeloCliente()) {
            throw new RegraNegocioException("Só é possível cancelar pedidos em análise");
        }
        pedido.setStatus(StatusPedido.CANCELADO);
        return PedidoResponse.paraCliente(pedido);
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

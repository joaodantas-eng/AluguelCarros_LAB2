package br.pucminas.aluguelcarros.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;

/**
 * Pedido como o front mostra. Os campos do cliente (nome, CPF, celular) vão nulos
 * para o próprio cliente e preenchidos só para a equipe da locadora.
 */
public record PedidoResponse(Long id, Long automovelId, String automovelDescricao, Integer numeroFrota,
        Categoria categoria, LocalDateTime retirada, LocalDateTime devolucao, LocalDateTime devolucaoReal,
        Integer quantidadeDiarias, BigDecimal valorDiaria, BigDecimal valorTotal, StatusPedido status,
        String observacao, String parecer, LocalDateTime criadoEm, String clienteNome, String clienteCpf,
        String clienteCelular) {

    // Visão do próprio cliente: sem repetir os dados dele
    public static PedidoResponse paraCliente(PedidoAluguel p) {
        Automovel a = p.getAutomovel();
        return new PedidoResponse(p.getId(), a.getId(), a.getMarca() + " " + a.getModelo(), a.getNumeroFrota(),
                a.getCategoria(), p.getRetirada(), p.getDevolucao(), p.getDevolucaoReal(), p.getQuantidadeDiarias(),
                p.getValorDiaria(), p.getValorTotal(), p.getStatus(), p.getObservacao(), p.getParecer(),
                p.getCriadoEm(), null, null, null);
    }

    // Visão da equipe da locadora: com nome, CPF e celular do cliente
    public static PedidoResponse paraEquipe(PedidoAluguel p) {
        PedidoResponse base = paraCliente(p);
        Cliente c = p.getCliente();
        return new PedidoResponse(base.id(), base.automovelId(), base.automovelDescricao(), base.numeroFrota(),
                base.categoria(), base.retirada(), base.devolucao(), base.devolucaoReal(), base.quantidadeDiarias(),
                base.valorDiaria(), base.valorTotal(), base.status(), base.observacao(), base.parecer(),
                base.criadoEm(), c.getNome(), c.getCpf(), c.getCelular());
    }
}

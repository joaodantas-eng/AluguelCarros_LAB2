package br.pucminas.aluguelcarros.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.SituacaoCliente;
import br.pucminas.aluguelcarros.model.StatusPedido;

/**
 * Pedido como o front mostra. Os campos do cliente (nome, CPF, celular e situação) vão nulos
 * para o próprio cliente e preenchidos só para a equipe da locadora.
 */
public record PedidoResponse(Long id, Long automovelId, String automovelDescricao, Integer numeroFrota,
        Categoria categoria, LocalDateTime retirada, LocalDateTime devolucao, LocalDateTime devolucaoReal,
        Integer quantidadeDiarias, BigDecimal valorDiaria, BigDecimal valorTotal, StatusPedido status,
        String observacao, String parecer, LocalDateTime criadoEm, String clienteNome, String clienteCpf,
        String clienteCelular, SituacaoCliente situacaoCliente, BigDecimal caucao) {

    // Visão do próprio cliente: sem repetir os dados dele
    public static PedidoResponse paraCliente(PedidoAluguel p) {
        return montar(p, null);
    }

    // Visão da equipe da locadora: com nome, CPF, celular e situação do cliente
    public static PedidoResponse paraEquipe(PedidoAluguel p) {
        return montar(p, p.getCliente());
    }

    // A caução é lida do carro na hora da resposta; os dados do cliente só vão se ele for informado
    private static PedidoResponse montar(PedidoAluguel p, Cliente cliente) {
        Automovel a = p.getAutomovel();
        return new PedidoResponse(p.getId(), a.getId(), a.getMarca() + " " + a.getModelo(), a.getNumeroFrota(),
                a.getCategoria(), p.getRetirada(), p.getDevolucao(), p.getDevolucaoReal(), p.getQuantidadeDiarias(),
                p.getValorDiaria(), p.getValorTotal(), p.getStatus(), p.getObservacao(), p.getParecer(),
                p.getCriadoEm(), cliente == null ? null : cliente.getNome(),
                cliente == null ? null : cliente.getCpf(), cliente == null ? null : cliente.getCelular(),
                cliente == null ? null : cliente.getSituacao(), a.getCaucao());
    }
}

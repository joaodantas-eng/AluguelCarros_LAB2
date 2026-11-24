package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.SituacaoCliente;

/** Linha da tela de clientes da equipe: nome, CPF, celular, situação e quantos pedidos já fez. */
public record ClienteResumoResponse(Long id, String nome, String cpf, String celular, long quantidadePedidos,
        SituacaoCliente situacao) {

    static ClienteResumoResponse de(Cliente c, long quantidadePedidos) {
        return new ClienteResumoResponse(c.getId(), c.getNome(), c.getCpf(), c.getCelular(), quantidadePedidos,
                c.getSituacao());
    }
}

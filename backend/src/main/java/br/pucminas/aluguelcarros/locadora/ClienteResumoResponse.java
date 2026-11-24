package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.model.Cliente;

/** Linha da tela de clientes da equipe: só nome, CPF, celular e quantos pedidos já fez. */
public record ClienteResumoResponse(Long id, String nome, String cpf, String celular, long quantidadePedidos) {

    static ClienteResumoResponse de(Cliente c, long quantidadePedidos) {
        return new ClienteResumoResponse(c.getId(), c.getNome(), c.getCpf(), c.getCelular(), quantidadePedidos);
    }
}

package br.pucminas.aluguelcarros.cliente;

import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.SituacaoCliente;

/** Perfil do cliente, com a situação dele na locadora. CPF e celular saem como estão guardados (só dígitos). */
public record PerfilResponse(String nome, String cpf, String celular, SituacaoCliente situacao) {

    public static PerfilResponse de(Cliente c) {
        return new PerfilResponse(c.getNome(), c.getCpf(), c.getCelular(), c.getSituacao());
    }
}

package br.pucminas.aluguelcarros.cliente;

import com.fasterxml.jackson.annotation.JsonInclude;

import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.SituacaoCliente;

/**
 * Perfil do cliente, com a situação dele na locadora. CPF e celular saem como estão guardados (só dígitos).
 * token só vem depois de uma troca de senha: o token antigo deixou de valer e o front guarda este.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PerfilResponse(String nome, String cpf, String celular, SituacaoCliente situacao, String token) {

    public static PerfilResponse de(Cliente c) {
        return de(c, null);
    }

    public static PerfilResponse de(Cliente c, String token) {
        return new PerfilResponse(c.getNome(), c.getCpf(), c.getCelular(), c.getSituacao(), token);
    }
}

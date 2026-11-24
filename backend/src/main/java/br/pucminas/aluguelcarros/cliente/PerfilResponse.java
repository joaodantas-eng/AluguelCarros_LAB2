package br.pucminas.aluguelcarros.cliente;

import br.pucminas.aluguelcarros.model.Cliente;

/** Perfil do cliente. CPF e celular saem como estão guardados (só dígitos). */
public record PerfilResponse(String nome, String cpf, String celular) {

    public static PerfilResponse de(Cliente c) {
        return new PerfilResponse(c.getNome(), c.getCpf(), c.getCelular());
    }
}

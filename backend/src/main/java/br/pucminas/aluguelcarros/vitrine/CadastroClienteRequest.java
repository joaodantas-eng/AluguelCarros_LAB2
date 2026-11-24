package br.pucminas.aluguelcarros.vitrine;

import jakarta.validation.constraints.NotBlank;

/** Cadastro do cliente na vitrine: só o mínimo (CPF e celular podem vir com pontuação). */
public record CadastroClienteRequest(@NotBlank String nome, @NotBlank String cpf, @NotBlank String celular,
        @NotBlank String senha) {
}

package br.pucminas.aluguelcarros.vitrine;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cadastro do cliente na vitrine: só o mínimo (CPF e celular podem vir com pontuação). */
public record CadastroClienteRequest(
        @NotBlank @Size(max = 255, message = "O nome pode ter no máximo 255 caracteres") String nome,
        @NotBlank String cpf,
        @NotBlank String celular,
        // O tamanho da senha (mínimo e máximo de 72 bytes) é conferido no serviço (regras/Senha)
        @NotBlank String senha) {
}

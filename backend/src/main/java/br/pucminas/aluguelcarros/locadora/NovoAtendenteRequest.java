package br.pucminas.aluguelcarros.locadora;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Atendente novo: nome, e-mail (o login) e a senha inicial. */
public record NovoAtendenteRequest(
        @NotBlank(message = "Informe o nome") @Size(max = 255, message = "O nome pode ter no máximo 255 caracteres") String nome,
        // O formato é conferido no serviço, depois de tirar os espaços
        @NotBlank(message = "Informe o e-mail") @Size(max = 255, message = "O e-mail pode ter no máximo 255 caracteres") String email,
        // O tamanho da senha (mínimo e máximo de 72 bytes) é conferido no serviço (regras/Senha)
        @NotBlank(message = "Informe a senha inicial") String senha) {
}

package br.pucminas.aluguelcarros.plataforma;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cadastro de uma locadora com o dono dela. O resto (cor, logo, regras) o dono ajusta em Primeiros passos. */
public record NovaLocadoraRequest(
        @NotBlank(message = "Informe o CNPJ") String cnpj,
        @NotBlank(message = "Informe o nome da locadora") @Size(max = 255, message = "O nome pode ter no máximo 255 caracteres") String nome,
        @NotBlank(message = "Informe o endereço no site") String slug,
        @NotBlank(message = "Informe o endereço") @Size(max = 500, message = "O endereço pode ter no máximo 500 caracteres") String endereco,
        @NotBlank(message = "Informe o telefone") String telefone,
        @NotBlank(message = "Informe o WhatsApp") String whatsapp,
        @NotBlank(message = "Informe o nome do dono") @Size(max = 255, message = "O nome pode ter no máximo 255 caracteres") String donoNome,
        @NotBlank(message = "Informe o e-mail do dono") @Size(max = 255, message = "O e-mail pode ter no máximo 255 caracteres") String donoEmail) {
}

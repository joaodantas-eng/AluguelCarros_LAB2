package br.pucminas.aluguelcarros.locadora;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Configurações editáveis pelo dono. Slug e CNPJ não entram: não mudam por aqui. */
public record ConfiguracoesRequest(
        @NotBlank(message = "Informe o nome da locadora") @Size(max = 255, message = "O nome pode ter no máximo 255 caracteres") String nome,
        @NotBlank(message = "Informe a cor principal") @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "A cor deve estar no formato #RRGGBB") String corPrincipal,
        @Size(max = 500, message = "O endereço da logo pode ter no máximo 500 caracteres") String logoUrl,
        @NotBlank(message = "Informe o endereço") @Size(max = 500, message = "O endereço pode ter no máximo 500 caracteres") String endereco,
        @NotBlank(message = "Informe o telefone") @Size(max = 30, message = "O telefone pode ter no máximo 30 caracteres") String telefone,
        @NotBlank(message = "Informe o WhatsApp") @Size(max = 30, message = "O WhatsApp pode ter no máximo 30 caracteres") String whatsapp,
        @NotNull(message = "Informe o intervalo entre aluguéis") @Min(value = 0, message = "O intervalo deve ficar entre 0 e 30 dias") @Max(value = 30, message = "O intervalo deve ficar entre 0 e 30 dias") Integer intervaloEntreAlugueisDias) {
}

package br.pucminas.aluguelcarros.locadora;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Configurações editáveis pelo dono. Slug e CNPJ não entram: não mudam por aqui. */
public record ConfiguracoesRequest(
        @NotBlank(message = "Informe o nome da locadora") String nome,
        @NotBlank(message = "Informe a cor principal") @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "A cor deve estar no formato #RRGGBB") String corPrincipal,
        String logoUrl,
        @NotBlank(message = "Informe o endereço") String endereco,
        @NotBlank(message = "Informe o telefone") String telefone,
        @NotBlank(message = "Informe o WhatsApp") String whatsapp,
        @NotNull(message = "Informe o intervalo entre aluguéis") @Min(value = 0, message = "O intervalo deve ficar entre 0 e 30 dias") @Max(value = 30, message = "O intervalo deve ficar entre 0 e 30 dias") Integer intervaloEntreAlugueisDias) {
}

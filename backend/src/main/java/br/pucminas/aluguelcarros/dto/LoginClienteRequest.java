package br.pucminas.aluguelcarros.dto;

import jakarta.validation.constraints.NotBlank;

/** Dados de login do cliente (CPF com ou sem pontuação). */
public record LoginClienteRequest(@NotBlank String cpf, @NotBlank String senha) {
}

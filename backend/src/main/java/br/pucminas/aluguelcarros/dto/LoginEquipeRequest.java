package br.pucminas.aluguelcarros.dto;

import jakarta.validation.constraints.NotBlank;

/** Dados de login de dono ou atendente. */
public record LoginEquipeRequest(@NotBlank String email, @NotBlank String senha) {
}

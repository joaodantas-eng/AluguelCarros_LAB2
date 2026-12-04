package br.pucminas.aluguelcarros.locadora;

import jakarta.validation.constraints.NotNull;

/** Ativar (true) ou desativar (false) alguém da equipe. */
public record AtivoRequest(@NotNull(message = "Informe se fica ativo") Boolean ativo) {
}

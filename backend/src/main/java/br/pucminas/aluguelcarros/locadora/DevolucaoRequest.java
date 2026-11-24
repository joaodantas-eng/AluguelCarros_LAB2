package br.pucminas.aluguelcarros.locadora;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

/** Data e hora em que o carro realmente voltou. */
public record DevolucaoRequest(@NotNull LocalDateTime devolucaoReal) {
}

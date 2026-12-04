package br.pucminas.aluguelcarros.locadora;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

/** Bloqueio do carro por datas. Datas em ISO, ex.: 2026-12-10T00:00. O motivo é conferido no serviço. */
public record BloqueioRequest(
        @NotNull(message = "Informe a data inicial") LocalDateTime inicio,
        @NotNull(message = "Informe a data final") LocalDateTime fim,
        String motivo) {
}

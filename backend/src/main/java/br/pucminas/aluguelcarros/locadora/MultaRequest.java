package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

/** Multa do carro. Data e hora em ISO (2026-12-09T14:30). A descrição e o valor são conferidos no serviço. */
public record MultaRequest(
        @NotNull(message = "Informe a data e a hora da infração") LocalDateTime dataInfracao,
        String descricao,
        BigDecimal valor) {
}

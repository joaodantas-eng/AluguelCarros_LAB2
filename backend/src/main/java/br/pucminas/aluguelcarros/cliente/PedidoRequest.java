package br.pucminas.aluguelcarros.cliente;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

/** Pedido (ou alteração) feito pelo cliente. Datas em ISO, ex.: 2026-12-12T09:00. */
public record PedidoRequest(
        @NotNull(message = "Informe o automóvel") Long automovelId,
        @NotNull(message = "Informe a data de retirada") LocalDateTime retirada,
        @NotNull(message = "Informe a data de devolução") LocalDateTime devolucao,
        String observacao) {
}

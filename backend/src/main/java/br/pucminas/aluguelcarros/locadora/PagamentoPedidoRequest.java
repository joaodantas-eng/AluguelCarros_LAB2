package br.pucminas.aluguelcarros.locadora;

import jakarta.validation.constraints.NotNull;

/** Marca o pedido como pago (true) ou desfaz (false). */
public record PagamentoPedidoRequest(@NotNull(message = "Informe se o pedido foi pago") Boolean pago) {
}

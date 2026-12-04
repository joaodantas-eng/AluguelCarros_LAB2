package br.pucminas.aluguelcarros.regras;

import java.math.BigDecimal;

/**
 * Preço de um aluguel: subtotal (diárias × diária), o desconto por período aplicado (0 = sem desconto)
 * e o total já com o desconto. Valores com 2 casas.
 */
public record Preco(BigDecimal subtotal, int descontoPct, BigDecimal valorDesconto, BigDecimal total) {
}

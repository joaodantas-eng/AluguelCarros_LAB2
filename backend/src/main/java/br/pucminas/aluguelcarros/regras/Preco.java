package br.pucminas.aluguelcarros.regras;

import java.math.BigDecimal;

/**
 * Preço de um aluguel: subtotal (diárias × diária), o desconto por período aplicado (0 = sem desconto),
 * o total já com o desconto e a faixa que deu o desconto (7 ou 30 diárias; nula sem desconto).
 * Valores com 2 casas.
 */
public record Preco(BigDecimal subtotal, int descontoPct, BigDecimal valorDesconto, BigDecimal total,
        Integer faixaDescontoDias) {
}

package br.pucminas.aluguelcarros.regras;

import java.math.BigDecimal;

/**
 * Preço de um aluguel: subtotal (diárias × diária), o desconto por período aplicado (0 = sem desconto),
 * o total, a faixa que deu o desconto (7 ou 30 diárias; nula sem desconto) e a soma dos adicionais
 * escolhidos. total = subtotal − desconto + adicionais (o desconto não vale para os adicionais).
 * Valores com 2 casas.
 */
public record Preco(BigDecimal subtotal, int descontoPct, BigDecimal valorDesconto, BigDecimal total,
        Integer faixaDescontoDias, BigDecimal valorAdicionais) {
}

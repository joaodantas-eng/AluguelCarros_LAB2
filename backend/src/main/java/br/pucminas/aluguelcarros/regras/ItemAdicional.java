package br.pucminas.aluguelcarros.regras;

import java.math.BigDecimal;

import br.pucminas.aluguelcarros.model.CobrancaAdicional;

/** Um adicional escolhido no pedido, só com o que o cálculo do preço precisa. */
public record ItemAdicional(BigDecimal valor, CobrancaAdicional cobranca) {
}

package br.pucminas.aluguelcarros.dto;

import java.math.BigDecimal;

import br.pucminas.aluguelcarros.model.CobrancaAdicional;
import br.pucminas.aluguelcarros.model.PedidoAdicional;

/** Um adicional gravado no pedido: o retrato de quando o pedido foi feito e quanto deu no aluguel. */
public record AdicionalDoPedidoResponse(String nome, BigDecimal valor, CobrancaAdicional cobranca,
        BigDecimal valorTotal) {

    public static AdicionalDoPedidoResponse de(PedidoAdicional a) {
        return new AdicionalDoPedidoResponse(a.getNome(), a.getValor(), a.getCobranca(), a.getValorTotal());
    }
}

package br.pucminas.aluguelcarros.vitrine;

import java.math.BigDecimal;

import br.pucminas.aluguelcarros.model.Adicional;
import br.pucminas.aluguelcarros.model.CobrancaAdicional;

/** Adicional ativo da locadora como a vitrine mostra (página do carro e revisão do pedido). */
public record AdicionalPublicoResponse(Long id, String nome, BigDecimal valor, CobrancaAdicional cobranca) {

    static AdicionalPublicoResponse de(Adicional a) {
        return new AdicionalPublicoResponse(a.getId(), a.getNome(), a.getValor(), a.getCobranca());
    }
}

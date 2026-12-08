package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;

import br.pucminas.aluguelcarros.model.Adicional;
import br.pucminas.aluguelcarros.model.CobrancaAdicional;

/** Adicional como o dono vê na tela Locadora (ativos e inativos). */
public record AdicionalResponse(Long id, String nome, BigDecimal valor, CobrancaAdicional cobranca, boolean ativo) {

    static AdicionalResponse de(Adicional a) {
        return new AdicionalResponse(a.getId(), a.getNome(), a.getValor(), a.getCobranca(), a.isAtivo());
    }
}

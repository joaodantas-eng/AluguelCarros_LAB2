package br.pucminas.aluguelcarros.consultas;

import java.math.BigDecimal;

/** Preço médio de um veículo na tabela FIPE. */
public record VeiculoFipe(String marca, String modelo, Integer ano, String combustivel, String codigoFipe,
        BigDecimal valor, String mesReferencia) {
}

package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;

import br.pucminas.aluguelcarros.model.CobrancaAdicional;

/**
 * Adicional da locadora. Tudo é conferido no serviço (com mensagens para o dono): nome de 2 a 40 caracteres,
 * já aparado; valor de R$ 0,01 a R$ 9.999,99, com até 2 casas; cobrança obrigatória; ativo nulo = ativo
 * (no cadastro) ou "não muda" (na alteração).
 */
public record AdicionalRequest(String nome, BigDecimal valor, CobrancaAdicional cobranca, Boolean ativo) {
}

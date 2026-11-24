package br.pucminas.aluguelcarros.model;

/**
 * Situação de um pedido de aluguel.
 * EM_ANALISE -> APROVADO -> RETIRADO -> DEVOLVIDO
 * EM_ANALISE -> REPROVADO
 * EM_ANALISE -> CANCELADO (cliente) e APROVADO -> CANCELADO (locadora)
 */
public enum StatusPedido {
    EM_ANALISE,
    APROVADO,
    REPROVADO,
    CANCELADO,
    RETIRADO,
    DEVOLVIDO
}

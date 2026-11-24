package br.pucminas.aluguelcarros.locadora;

import jakarta.validation.constraints.Size;

/**
 * Decisão da equipe sobre um pedido em análise. O parecer é obrigatório ao reprovar.
 * Com "aprovarCliente" marcado, aprovar o pedido também aprova o cliente (ignorado ao reprovar). */
public record AvaliacaoRequest(boolean aprovado, @Size(max = 500) String parecer, Boolean aprovarCliente) {
}

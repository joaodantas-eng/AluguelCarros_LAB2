package br.pucminas.aluguelcarros.locadora;

import jakarta.validation.constraints.Size;

/** Decisão da equipe sobre um pedido em análise. O parecer é obrigatório ao reprovar. */
public record AvaliacaoRequest(boolean aprovado, @Size(max = 500) String parecer) {
}

package br.pucminas.aluguelcarros.locadora;

import java.util.List;

/** A seção "Manutenção" do carro: o km atual (nulo quando desconhecido) e os lembretes. */
public record ManutencaoResponse(Integer kmAtual, List<LembreteResponse> lembretes) {
}

package br.pucminas.aluguelcarros.locadora;

/** Painel do dia da equipe: aprovados com retirada hoje, retirados com devolução hoje e pedidos em análise. */
public record ResumoDoDia(long retiradasHoje, long devolucoesHoje, long esperandoResposta) {
}

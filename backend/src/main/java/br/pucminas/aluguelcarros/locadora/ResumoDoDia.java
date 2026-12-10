package br.pucminas.aluguelcarros.locadora;

/**
 * Painel do dia da equipe: aprovados com retirada hoje, retirados com devolução hoje e pedidos em análise; e os
 * avisos da frota: lembretes de manutenção vencendo e multas pendentes.
 */
public record ResumoDoDia(long retiradasHoje, long devolucoesHoje, long esperandoResposta, long manutencoesVencendo,
        long multasPendentes) {
}

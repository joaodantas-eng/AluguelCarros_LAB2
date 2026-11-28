package br.pucminas.aluguelcarros.contrato;

/** Em que ponto está o contrato de um pedido. */
public enum SituacaoContrato {
    AGUARDANDO_CLIENTE,
    ASSINADO_CLIENTE,
    COMPLETO,
    ASSINADO_BALCAO
}

package br.pucminas.aluguelcarros.model;

/** Situação de uma multa do carro. A equipe troca à mão; o cliente não vê as multas no site. */
public enum SituacaoMulta {
    PENDENTE,
    COBRADA_DO_CLIENTE,
    PAGA_PELA_LOCADORA
}

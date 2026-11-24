package br.pucminas.aluguelcarros.model;

/** Como a locadora aprova os aluguéis: a cada pedido, uma vez por cliente, ou os dois jeitos juntos. */
public enum ModoAprovacao {
    POR_PEDIDO, POR_CLIENTE, MISTO
}

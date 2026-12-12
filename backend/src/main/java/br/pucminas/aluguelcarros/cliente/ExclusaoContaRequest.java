package br.pucminas.aluguelcarros.cliente;

/** Confirmação para excluir a própria conta: a senha atual do cliente. */
public record ExclusaoContaRequest(String senhaAtual) {
}

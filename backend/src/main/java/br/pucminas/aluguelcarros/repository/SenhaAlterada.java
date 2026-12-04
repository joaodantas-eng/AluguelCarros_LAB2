package br.pucminas.aluguelcarros.repository;

import java.time.LocalDateTime;

/**
 * Hora da última troca de senha de um usuário (em = nulo quando nunca trocou) e se ele está ativo
 * (cliente sempre está; funcionário desativado não).
 */
public record SenhaAlterada(LocalDateTime em, boolean ativo) {
}

package br.pucminas.aluguelcarros.repository;

import java.time.LocalDateTime;

/** Hora da última troca de senha de um usuário (em = nulo quando nunca trocou). */
public record SenhaAlterada(LocalDateTime em) {
}

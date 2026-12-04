package br.pucminas.aluguelcarros.regras;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Período em que um carro está ocupado por um pedido ou por um bloqueio: do início até livreAPartirDe.
// livreAPartirDe == null significa sem fim (carro retirado e ainda não devolvido).
// pedidoId == null: bloqueio por datas (não é pedido, nunca é ignorado na checagem de conflito).
public record Ocupacao(Long pedidoId, LocalDateTime inicio, LocalDate livreAPartirDe) {
}

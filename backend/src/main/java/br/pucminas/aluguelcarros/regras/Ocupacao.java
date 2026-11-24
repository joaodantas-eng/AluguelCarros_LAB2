package br.pucminas.aluguelcarros.regras;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Período em que um carro está ocupado por um pedido: da retirada até livreAPartirDe.
// livreAPartirDe == null significa sem fim (carro retirado e ainda não devolvido).
public record Ocupacao(Long pedidoId, LocalDateTime inicio, LocalDate livreAPartirDe) {
}

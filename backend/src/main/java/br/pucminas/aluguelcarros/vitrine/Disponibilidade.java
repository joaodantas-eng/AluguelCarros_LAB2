package br.pucminas.aluguelcarros.vitrine;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Resultado do cálculo para um carro e um período; tudo nulo quando não há datas. */
record Disponibilidade(Integer quantidadeDiarias, BigDecimal valorTotal, Boolean livre, LocalDate livreAPartirDe) {

    static final Disponibilidade SEM_DATAS = new Disponibilidade(null, null, null, null);
}

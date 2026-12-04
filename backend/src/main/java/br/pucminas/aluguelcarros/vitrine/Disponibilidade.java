package br.pucminas.aluguelcarros.vitrine;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Resultado do cálculo para um carro e um período; tudo nulo quando não há datas.
 * valorTotal já vem com o desconto por período (descontoPct 0 = sem desconto).
 */
record Disponibilidade(Integer quantidadeDiarias, BigDecimal valorTotal, Integer descontoPct,
        BigDecimal valorDesconto, Boolean livre, LocalDate livreAPartirDe) {

    static final Disponibilidade SEM_DATAS = new Disponibilidade(null, null, null, null, null, null);
}

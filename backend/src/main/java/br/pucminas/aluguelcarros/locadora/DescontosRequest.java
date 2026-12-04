package br.pucminas.aluguelcarros.locadora;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Desconto por período nas configurações: % a partir de 7 diárias (semana) e a partir de 30 (mês).
 * Nulo ou zero quer dizer "sem desconto" (é assim que o dono tira um desconto).
 */
public record DescontosRequest(
        @Min(value = 0, message = "O desconto deve ficar entre 0 e 50%") @Max(value = 50, message = "O desconto deve ficar entre 0 e 50%") Integer descontoSemanaPct,
        @Min(value = 0, message = "O desconto deve ficar entre 0 e 50%") @Max(value = 50, message = "O desconto deve ficar entre 0 e 50%") Integer descontoMesPct) {
}

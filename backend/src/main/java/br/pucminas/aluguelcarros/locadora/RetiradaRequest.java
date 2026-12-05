package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.model.NivelCombustivel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;

/** Km do painel e nível de combustível na retirada; os dois são opcionais (o PATCH pode vir sem corpo). */
public record RetiradaRequest(@PositiveOrZero @Max(9_999_999) Integer km, NivelCombustivel combustivel) {
}

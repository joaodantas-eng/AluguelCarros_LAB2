package br.pucminas.aluguelcarros.locadora;

import java.time.LocalDateTime;

import br.pucminas.aluguelcarros.model.NivelCombustivel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/** Data e hora em que o carro realmente voltou e, opcionais, o km do painel e o nível de combustível. */
public record DevolucaoRequest(@NotNull LocalDateTime devolucaoReal, @PositiveOrZero @Max(9_999_999) Integer km,
        NivelCombustivel combustivel) {
}

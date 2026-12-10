package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.model.SituacaoMulta;
import jakarta.validation.constraints.NotNull;

public record SituacaoMultaRequest(@NotNull(message = "Informe a situação") SituacaoMulta situacao) {
}

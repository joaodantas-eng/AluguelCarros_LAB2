package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.model.SituacaoCliente;
import jakarta.validation.constraints.NotNull;

/** Nova situação do cliente; a equipe só escolhe aprovar ou bloquear. */
public record SituacaoClienteRequest(@NotNull(message = "Escolha aprovar ou bloquear") SituacaoCliente situacao) {
}

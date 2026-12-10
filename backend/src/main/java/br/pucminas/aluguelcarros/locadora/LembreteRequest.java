package br.pucminas.aluguelcarros.locadora;

import java.time.LocalDate;

import br.pucminas.aluguelcarros.model.TipoManutencao;
import jakarta.validation.constraints.NotNull;

/** Lembrete de manutenção. Data em ISO (2027-01-12). A descrição e o "data ou km" são conferidos no serviço. */
public record LembreteRequest(
        @NotNull(message = "Informe o tipo") TipoManutencao tipo,
        String descricao,
        LocalDate dataLimite,
        Integer kmLimite) {
}

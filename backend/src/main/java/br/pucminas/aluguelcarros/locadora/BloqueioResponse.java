package br.pucminas.aluguelcarros.locadora;

import java.time.LocalDateTime;

import br.pucminas.aluguelcarros.model.BloqueioAutomovel;

public record BloqueioResponse(Long id, LocalDateTime inicio, LocalDateTime fim, String motivo) {

    static BloqueioResponse de(BloqueioAutomovel b) {
        return new BloqueioResponse(b.getId(), b.getInicio(), b.getFim(), b.getMotivo());
    }
}

package br.pucminas.aluguelcarros.locadora;

import java.time.LocalDateTime;

/** Bloqueio do carro por datas. Datas em ISO, ex.: 2026-12-10T00:00. As datas e o motivo são conferidos no serviço, depois de achar o carro. */
public record BloqueioRequest(
        LocalDateTime inicio,
        LocalDateTime fim,
        String motivo) {
}

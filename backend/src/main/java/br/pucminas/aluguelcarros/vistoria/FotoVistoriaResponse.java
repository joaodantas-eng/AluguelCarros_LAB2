package br.pucminas.aluguelcarros.vistoria;

import java.time.LocalDateTime;

/** Uma foto da vistoria na listagem (sem os bytes, que vêm pela rota da foto, com o token). */
public record FotoVistoriaResponse(Long id, MomentoVistoria momento, int ordem, LocalDateTime criadaEm) {
}

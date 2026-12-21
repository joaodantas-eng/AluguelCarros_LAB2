package br.pucminas.aluguelcarros.locadora;

import java.util.Set;

import br.pucminas.aluguelcarros.model.DocumentoExigido;
import jakarta.validation.constraints.Size;

/**
 * Decisão da equipe sobre um pedido em análise. O parecer é obrigatório ao reprovar.
 * Com "aprovarCliente" marcado, aprovar o pedido também aprova o cliente (ignorado ao reprovar).
 * "documentosConferidos" são os documentos que a equipe marcou como recebidos (pelo WhatsApp); ao aprovar, têm de
 * cobrir os que o carro exige. Só é conferido na requisição: o sistema não guarda documento nem esta lista.
 */
public record AvaliacaoRequest(boolean aprovado, @Size(max = 500) String parecer, Boolean aprovarCliente,
        Set<DocumentoExigido> documentosConferidos) {
}

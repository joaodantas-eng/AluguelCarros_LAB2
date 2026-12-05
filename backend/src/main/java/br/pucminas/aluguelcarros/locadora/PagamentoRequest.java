package br.pucminas.aluguelcarros.locadora;

import jakarta.validation.constraints.Size;

/** Pagamento nas configurações: a chave Pix. Nula ou em branco quer dizer "sem chave" (é assim que o dono a tira). */
public record PagamentoRequest(
        @Size(max = 120, message = "A chave Pix pode ter no máximo 120 caracteres") String chavePix) {
}

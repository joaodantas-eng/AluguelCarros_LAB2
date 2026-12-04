package br.pucminas.aluguelcarros.contrato;

import java.time.LocalDateTime;

/** Linha da busca de contratos da equipe: sem os PDFs. Nome e CPF são a cópia guardada no contrato. */
public record ContratoResumoResponse(Long pedidoId, String codigo, SituacaoContrato situacao, String clienteNome,
        String clienteCpf, boolean contaExcluida, String placa, String carro, LocalDateTime retirada,
        String hashFinal) {
}

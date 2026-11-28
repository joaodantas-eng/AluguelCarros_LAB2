package br.pucminas.aluguelcarros.contrato;

/** O que a resposta do pedido precisa do contrato, sem os PDFs (bytea). */
public record ResumoContrato(Long id, Long pedidoId, SituacaoContrato situacao, String codigo, String hashFinal) {

    public static ResumoContrato de(ContratoLocacao c) {
        return new ResumoContrato(c.getId(), c.getPedido().getId(), c.getSituacao(), c.getCodigo(), c.getHashFinal());
    }
}

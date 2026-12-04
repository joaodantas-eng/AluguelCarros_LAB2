package br.pucminas.aluguelcarros.contrato;

/** O que a resposta do pedido precisa do contrato, sem os PDFs (bytea). */
public record ResumoContrato(Long id, Long pedidoId, SituacaoContrato situacao, String codigo, String hashFinal,
        String clienteNome, String clienteCpf, boolean conferidoPorCodigo) {

    public static ResumoContrato de(ContratoLocacao c) {
        return new ResumoContrato(c.getId(), c.getPedido().getId(), c.getSituacao(), c.getCodigo(), c.getHashFinal(),
                c.getClienteNome(), c.getClienteCpf(), c.isConferidoPorCodigo());
    }
}

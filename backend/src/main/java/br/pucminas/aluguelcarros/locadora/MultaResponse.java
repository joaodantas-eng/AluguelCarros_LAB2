package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.Multa;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.SituacaoMulta;

/**
 * Multa para a equipe. pedidoId nulo: o carro estava com a locadora. Com pedido, o nome e o celular do cliente
 * (para o "Avisar pelo WhatsApp"); nulos quando o cliente excluiu a conta e o pedido ficou guardado.
 */
public record MultaResponse(Long id, LocalDateTime dataInfracao, String descricao, BigDecimal valor,
        SituacaoMulta situacao, Long pedidoId, String clienteNome, String clienteCelular) {

    static MultaResponse de(Multa m) {
        PedidoAluguel p = m.getPedido();
        Cliente c = p == null ? null : p.getCliente();
        return new MultaResponse(m.getId(), m.getDataInfracao(), m.getDescricao(), m.getValor(), m.getSituacao(),
                p == null ? null : p.getId(), c == null ? null : c.getNome(), c == null ? null : c.getCelular());
    }
}

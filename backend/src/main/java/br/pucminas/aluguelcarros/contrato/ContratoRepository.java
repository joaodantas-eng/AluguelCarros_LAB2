package br.pucminas.aluguelcarros.contrato;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface ContratoRepository extends JpaRepository<ContratoLocacao, Long> {

    Optional<ContratoLocacao> findByPedidoId(Long pedidoId);

    Optional<ContratoLocacao> findByLocadoraIdAndPedidoId(Long locadoraId, Long pedidoId);

    boolean existsByCodigo(String codigo);

    /**
     * Contrato do pedido com a linha travada até o fim da transação (select ... for update):
     * dois envios ao mesmo tempo esperam um pelo outro, e o segundo já vê a situação gravada pelo primeiro.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ContratoLocacao c where c.pedido.id = :pedidoId")
    Optional<ContratoLocacao> travarPorPedido(@Param("pedidoId") Long pedidoId);

    // Projeção sem os bytea: o @Basic(LAZY) não tem efeito sem bytecode enhancement
    @Query("""
            select new br.pucminas.aluguelcarros.contrato.ResumoContrato(c.id, c.pedido.id, c.situacao, c.codigo, c.hashFinal)
              from ContratoLocacao c
             where c.pedido.id in :pedidoIds
            """)
    List<ResumoContrato> findByPedidoIdIn(@Param("pedidoIds") Collection<Long> pedidoIds);

    @Query("""
            select new br.pucminas.aluguelcarros.contrato.ResumoContrato(c.id, c.pedido.id, c.situacao, c.codigo, c.hashFinal)
              from ContratoLocacao c
             where c.pedido.id = :pedidoId
            """)
    Optional<ResumoContrato> resumoDoPedido(@Param("pedidoId") Long pedidoId);

    /** Resumos de uma página de pedidos numa consulta só (sem uma consulta por pedido). */
    default Map<Long, ResumoContrato> resumosPorPedido(Collection<Long> pedidoIds) {
        if (pedidoIds.isEmpty()) {
            return Map.of();
        }
        return findByPedidoIdIn(pedidoIds).stream()
                .collect(Collectors.toMap(ResumoContrato::pedidoId, Function.identity()));
    }
}

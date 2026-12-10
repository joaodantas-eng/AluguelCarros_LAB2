package br.pucminas.aluguelcarros.vistoria;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FotoVistoriaRepository extends JpaRepository<FotoVistoria, Long> {

    /** Só o necessário para listar: nunca os bytes. */
    interface Resumo {
        Long getId();
        MomentoVistoria getMomento();
        int getOrdem();
        LocalDateTime getCriadaEm();
    }

    /** Só o necessário para decidir se a foto pode ser apagada (sem os bytes). */
    interface Situacao {
        Long getId();
        MomentoVistoria getMomento();
    }

    @Query("select f.id as id, f.momento as momento, f.ordem as ordem, f.criadaEm as criadaEm "
            + "from FotoVistoria f where f.pedido.id = :pedidoId order by f.momento, f.ordem, f.id")
    List<Resumo> resumosDoPedido(@Param("pedidoId") Long pedidoId);

    @Query("select f.id from FotoVistoria f where f.pedido.id = :pedidoId and f.momento = :momento "
            + "order by f.ordem, f.id")
    List<Long> idsDoMomento(@Param("pedidoId") Long pedidoId, @Param("momento") MomentoVistoria momento);

    @Query("select f.id as id, f.momento as momento from FotoVistoria f where f.id = :id and f.pedido.id = :pedidoId")
    Optional<Situacao> situacaoNoPedido(@Param("id") Long id, @Param("pedidoId") Long pedidoId);

    // O pedido (e com ele a locadora ou o cliente) entra na própria consulta: foto de outro pedido não é encontrada
    Optional<FotoVistoria> findByIdAndPedidoIdAndPedidoLocadoraId(Long id, Long pedidoId, Long locadoraId);

    Optional<FotoVistoria> findByIdAndPedidoIdAndPedidoClienteId(Long id, Long pedidoId, Long clienteId);

    long countByPedidoIdAndMomento(Long pedidoId, MomentoVistoria momento);

    long countByPedidoId(Long pedidoId);

    @Modifying
    @Query("update FotoVistoria f set f.ordem = :ordem where f.id = :id")
    void mudarOrdem(@Param("id") Long id, @Param("ordem") int ordem);

    @Modifying
    @Query("delete from FotoVistoria f where f.id = :id and f.pedido.id = :pedidoId")
    int apagarDoPedido(@Param("id") Long id, @Param("pedidoId") Long pedidoId);
}

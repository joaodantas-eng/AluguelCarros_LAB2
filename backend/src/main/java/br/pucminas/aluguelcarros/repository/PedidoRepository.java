package br.pucminas.aluguelcarros.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;

public interface PedidoRepository extends JpaRepository<PedidoAluguel, Long> {

    /** Quantos pedidos (de qualquer status) cada carro já teve. */
    interface ContagemPorCarro {
        Long getAutomovelId();
        long getTotal();
    }

    List<PedidoAluguel> findByAutomovelIdAndStatusIn(Long automovelId, Collection<StatusPedido> status);

    // Uma consulta só para uma página de carros da vitrine (quem agrupa por carro é o chamador)
    List<PedidoAluguel> findByAutomovelIdInAndStatusIn(Collection<Long> automovelIds, Collection<StatusPedido> status);

    @Query("select p.automovel.id as automovelId, count(p) as total from PedidoAluguel p "
            + "where p.locadora.id = :locadoraId group by p.automovel.id")
    List<ContagemPorCarro> contarPorCarro(@Param("locadoraId") Long locadoraId);

    /** Faturamento e quantidade de aluguéis devolvidos num período (uma linha só). */
    interface TotalDevolvido {
        BigDecimal getFaturamento();
        long getAlugueis();
    }

    /** Um aluguel que toca o período do relatório, só com o que a conta de dias precisa. */
    interface AluguelDoPeriodo {
        Long getAutomovelId();
        LocalDateTime getRetirada();
        LocalDateTime getFim();
    }

    // Relatório: soma o total (já com desconto) e os extras dos DEVOLVIDO com devolução real em [inicio, fim)
    @Query("select coalesce(sum(p.valorTotal + p.valorExtras), 0) as faturamento, count(p) as alugueis "
            + "from PedidoAluguel p where p.locadora.id = :locadoraId and p.status = :devolvido "
            + "and p.devolucaoReal >= :inicio and p.devolucaoReal < :fim")
    TotalDevolvido totalDevolvido(@Param("locadoraId") Long locadoraId, @Param("devolvido") StatusPedido devolvido,
            @Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim);

    // Relatório: aluguéis que cruzam [inicio, fim). O fim é a devolução real (DEVOLVIDO) ou a prevista (os outros)
    @Query("select p.automovel.id as automovelId, p.retirada as retirada, "
            + "(case when p.status = :devolvido and p.devolucaoReal is not null then p.devolucaoReal else p.devolucao end) as fim "
            + "from PedidoAluguel p where p.locadora.id = :locadoraId and p.status in :status and p.retirada < :fimDoPeriodo "
            + "and (case when p.status = :devolvido and p.devolucaoReal is not null then p.devolucaoReal else p.devolucao end) > :inicio")
    List<AluguelDoPeriodo> alugueisQueCruzam(@Param("locadoraId") Long locadoraId,
            @Param("status") Collection<StatusPedido> status, @Param("devolvido") StatusPedido devolvido,
            @Param("inicio") LocalDateTime inicio, @Param("fimDoPeriodo") LocalDateTime fimDoPeriodo);

    Optional<PedidoAluguel> findByIdAndLocadoraId(Long id, Long locadoraId);

    Optional<PedidoAluguel> findByIdAndClienteId(Long id, Long clienteId);

    @EntityGraph(attributePaths = {"cliente", "automovel"})
    Page<PedidoAluguel> findByLocadoraId(Long locadoraId, Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "automovel"})
    Page<PedidoAluguel> findByLocadoraIdAndStatusIn(Long locadoraId, Collection<StatusPedido> status, Pageable pageable);

    // Painel do dia: pedidos com retirada (ou devolução) dentro de [inicio, fim), o dia de hoje
    @EntityGraph(attributePaths = {"cliente", "automovel"})
    Page<PedidoAluguel> findByLocadoraIdAndStatusAndRetiradaGreaterThanEqualAndRetiradaLessThan(Long locadoraId,
            StatusPedido status, LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "automovel"})
    Page<PedidoAluguel> findByLocadoraIdAndStatusAndDevolucaoGreaterThanEqualAndDevolucaoLessThan(Long locadoraId,
            StatusPedido status, LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    long countByLocadoraIdAndStatusAndRetiradaGreaterThanEqualAndRetiradaLessThan(Long locadoraId,
            StatusPedido status, LocalDateTime inicio, LocalDateTime fim);

    long countByLocadoraIdAndStatusAndDevolucaoGreaterThanEqualAndDevolucaoLessThan(Long locadoraId,
            StatusPedido status, LocalDateTime inicio, LocalDateTime fim);

    long countByLocadoraIdAndStatus(Long locadoraId, StatusPedido status);

    @EntityGraph(attributePaths = {"cliente", "automovel"})
    List<PedidoAluguel> findByClienteIdOrderByIdDesc(Long clienteId);

    boolean existsByAutomovelId(Long automovelId);

    long countByClienteId(Long clienteId);

    boolean existsByClienteIdAndStatusIn(Long clienteId, Collection<StatusPedido> status);
}

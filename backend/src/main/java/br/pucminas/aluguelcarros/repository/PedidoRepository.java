package br.pucminas.aluguelcarros.repository;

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

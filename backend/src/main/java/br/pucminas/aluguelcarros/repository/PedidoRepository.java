package br.pucminas.aluguelcarros.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;

public interface PedidoRepository extends JpaRepository<PedidoAluguel, Long> {

    List<PedidoAluguel> findByAutomovelIdAndStatusIn(Long automovelId, Collection<StatusPedido> status);

    Optional<PedidoAluguel> findByIdAndLocadoraId(Long id, Long locadoraId);

    Optional<PedidoAluguel> findByIdAndClienteId(Long id, Long clienteId);

    Page<PedidoAluguel> findByLocadoraId(Long locadoraId, Pageable pageable);

    Page<PedidoAluguel> findByLocadoraIdAndStatusIn(Long locadoraId, Collection<StatusPedido> status, Pageable pageable);

    List<PedidoAluguel> findByClienteIdOrderByIdDesc(Long clienteId);

    boolean existsByAutomovelId(Long automovelId);

    long countByClienteId(Long clienteId);

    boolean existsByClienteIdAndStatusIn(Long clienteId, Collection<StatusPedido> status);
}

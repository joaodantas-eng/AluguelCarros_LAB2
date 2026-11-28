package br.pucminas.aluguelcarros.contrato;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContratoRepository extends JpaRepository<ContratoLocacao, Long> {

    Optional<ContratoLocacao> findByPedidoId(Long pedidoId);

    Optional<ContratoLocacao> findByLocadoraIdAndPedidoId(Long locadoraId, Long pedidoId);

    boolean existsByCodigo(String codigo);
}

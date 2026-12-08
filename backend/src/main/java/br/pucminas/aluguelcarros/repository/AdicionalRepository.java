package br.pucminas.aluguelcarros.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.pucminas.aluguelcarros.model.Adicional;

public interface AdicionalRepository extends JpaRepository<Adicional, Long> {

    List<Adicional> findByLocadoraIdOrderByOrdemAscIdAsc(Long locadoraId);

    List<Adicional> findByLocadoraIdAndAtivoTrueOrderByOrdemAscIdAsc(Long locadoraId);

    // Os escolhidos no pedido: só os ativos e só da locadora (quem chama confere se vieram todos)
    List<Adicional> findByLocadoraIdAndAtivoTrueAndIdIn(Long locadoraId, Collection<Long> ids);

    Optional<Adicional> findByIdAndLocadoraId(Long id, Long locadoraId);

    long countByLocadoraId(Long locadoraId);
}

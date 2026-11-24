package br.pucminas.aluguelcarros.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.pucminas.aluguelcarros.model.Locadora;

public interface LocadoraRepository extends JpaRepository<Locadora, Long> {

    Optional<Locadora> findBySlugAndAtivaTrue(String slug);
}

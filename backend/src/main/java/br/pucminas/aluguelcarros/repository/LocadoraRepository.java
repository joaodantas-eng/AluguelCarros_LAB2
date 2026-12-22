package br.pucminas.aluguelcarros.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.aluguelcarros.model.Locadora;
import jakarta.persistence.LockModeType;

public interface LocadoraRepository extends JpaRepository<Locadora, Long> {

    Optional<Locadora> findBySlugAndAtivaTrue(String slug);

    boolean existsByCnpj(String cnpj);

    boolean existsBySlug(String slug);

    // Trava a linha da locadora até o fim da transação (ex.: o limite de adicionais conta um cadastro por vez)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Locadora l where l.id = :id")
    Optional<Locadora> travarPorId(@Param("id") Long id);
}

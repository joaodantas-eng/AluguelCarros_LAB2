package br.pucminas.aluguelcarros.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.aluguelcarros.model.Automovel;
import jakarta.persistence.LockModeType;

public interface AutomovelRepository extends JpaRepository<Automovel, Long> {

    /** Só o que o relatório precisa de cada carro (sem carregar a entidade inteira). */
    interface CarroDoRelatorio {
        Long getId();
        String getMarca();
        String getModelo();
        Integer getNumeroFrota();
    }

    @Query("select a.id as id, a.marca as marca, a.modelo as modelo, a.numeroFrota as numeroFrota "
            + "from Automovel a where a.locadora.id = :locadoraId and a.ativo = true")
    List<CarroDoRelatorio> carrosAtivosDoRelatorio(@Param("locadoraId") Long locadoraId);

    /** Só o que a agenda precisa de cada carro. */
    interface CarroDaAgenda {
        Long getId();
        String getMarca();
        String getModelo();
        Integer getNumeroFrota();
        String getPlaca();
    }

    @Query("select a.id as id, a.marca as marca, a.modelo as modelo, a.numeroFrota as numeroFrota, a.placa as placa "
            + "from Automovel a where a.locadora.id = :locadoraId and a.ativo = true order by a.numeroFrota, a.id")
    List<CarroDaAgenda> carrosAtivosDaAgenda(@Param("locadoraId") Long locadoraId);

    Optional<Automovel> findByIdAndLocadoraId(Long id, Long locadoraId);

    // Trava a linha do carro até o fim da transação (evita dois pedidos simultâneos no mesmo período)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Automovel a where a.id = :id")
    Optional<Automovel> travarPorId(@Param("id") Long id);

    List<Automovel> findByLocadoraIdAndAtivoTrue(Long locadoraId);

    Page<Automovel> findByLocadoraId(Long locadoraId, Pageable pageable);

    boolean existsByLocadoraIdAndAtivoTrue(Long locadoraId);

    boolean existsByLocadoraIdAndPlaca(Long locadoraId, String placa);

    boolean existsByLocadoraIdAndPlacaAndIdNot(Long locadoraId, String placa, Long id);

    boolean existsByLocadoraIdAndNumeroFrota(Long locadoraId, Integer numeroFrota);

    boolean existsByLocadoraIdAndNumeroFrotaAndIdNot(Long locadoraId, Integer numeroFrota, Long id);
}

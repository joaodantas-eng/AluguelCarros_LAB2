package br.pucminas.aluguelcarros.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.aluguelcarros.model.BloqueioAutomovel;

public interface BloqueioRepository extends JpaRepository<BloqueioAutomovel, Long> {

    // Bloqueios que ainda não terminaram, do mais próximo ao mais distante
    List<BloqueioAutomovel> findByAutomovelIdAndFimAfterOrderByInicioAsc(Long automovelId, LocalDateTime agora);

    // Os da página inteira da vitrine numa consulta só
    List<BloqueioAutomovel> findByAutomovelIdInAndFimAfter(Collection<Long> automovelIds, LocalDateTime agora);

    /** Um bloqueio na agenda da frota. */
    interface BloqueioDaAgenda {
        Long getAutomovelId();
        LocalDateTime getInicio();
        LocalDateTime getFim();
        String getMotivo();
    }

    // Agenda: bloqueios dos carros ativos da locadora que cruzam [inicio, fim)
    @Query("select b.automovel.id as automovelId, b.inicio as inicio, b.fim as fim, b.motivo as motivo "
            + "from BloqueioAutomovel b where b.automovel.locadora.id = :locadoraId and b.automovel.ativo = true "
            + "and b.inicio < :fim and b.fim > :inicio")
    List<BloqueioDaAgenda> bloqueiosDaAgenda(@Param("locadoraId") Long locadoraId,
            @Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim);

    Optional<BloqueioAutomovel> findByIdAndAutomovelId(Long id, Long automovelId);

    // Usado ao excluir o carro, antes da chave estrangeira reclamar
    @Modifying
    @Query("delete from BloqueioAutomovel b where b.automovel.id = :automovelId")
    void apagarTodosDoCarro(@Param("automovelId") Long automovelId);
}

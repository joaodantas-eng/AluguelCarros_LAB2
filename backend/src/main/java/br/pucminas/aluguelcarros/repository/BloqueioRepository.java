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

    Optional<BloqueioAutomovel> findByIdAndAutomovelId(Long id, Long automovelId);

    // Usado ao excluir o carro, antes da chave estrangeira reclamar
    @Modifying
    @Query("delete from BloqueioAutomovel b where b.automovel.id = :automovelId")
    void apagarTodosDoCarro(@Param("automovelId") Long automovelId);
}

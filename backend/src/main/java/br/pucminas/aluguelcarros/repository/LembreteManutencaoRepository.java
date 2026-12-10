package br.pucminas.aluguelcarros.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.aluguelcarros.model.LembreteManutencao;

public interface LembreteManutencaoRepository extends JpaRepository<LembreteManutencao, Long> {

    List<LembreteManutencao> findByAutomovelId(Long automovelId);

    Optional<LembreteManutencao> findByIdAndAutomovelId(Long id, Long automovelId);

    /** Um lembrete aberto, só com o que a conta do vencimento precisa. */
    interface LembreteAberto {
        Long getAutomovelId();
        LocalDate getDataLimite();
        Integer getKmLimite();
    }

    // Resumo do dia: lembretes abertos dos carros ativos da locadora que podem estar vencendo (pela data até o
    // limite, ou com km limite, que quem chama confere com o km atual do carro)
    @Query("select l.automovel.id as automovelId, l.dataLimite as dataLimite, l.kmLimite as kmLimite "
            + "from LembreteManutencao l where l.automovel.locadora.id = :locadoraId and l.automovel.ativo = true "
            + "and l.concluidoEm is null and (l.dataLimite <= :limiteData or l.kmLimite is not null)")
    List<LembreteAberto> abertosQuePodemVencer(@Param("locadoraId") Long locadoraId,
            @Param("limiteData") LocalDate limiteData);

    // Usado ao excluir o carro, antes da chave estrangeira reclamar
    @Modifying
    @Query("delete from LembreteManutencao l where l.automovel.id = :automovelId")
    void apagarTodosDoCarro(@Param("automovelId") Long automovelId);
}

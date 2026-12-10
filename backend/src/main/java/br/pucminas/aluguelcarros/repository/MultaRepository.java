package br.pucminas.aluguelcarros.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.aluguelcarros.model.Multa;
import br.pucminas.aluguelcarros.model.SituacaoMulta;

public interface MultaRepository extends JpaRepository<Multa, Long> {

    // A lista já traz o pedido e o cliente de cada multa (sem uma consulta por multa)
    @EntityGraph(attributePaths = {"pedido", "pedido.cliente"})
    List<Multa> findByAutomovelIdOrderByDataInfracaoDescIdDesc(Long automovelId);

    @EntityGraph(attributePaths = {"pedido", "pedido.cliente"})
    Optional<Multa> findByIdAndAutomovelId(Long id, Long automovelId);

    long countByAutomovelLocadoraIdAndSituacao(Long locadoraId, SituacaoMulta situacao);

    long countByAutomovelIdAndSituacao(Long automovelId, SituacaoMulta situacao);

    /** Quantas multas de uma situação cada carro tem. */
    interface ContagemPorCarro {
        Long getAutomovelId();
        long getQuantas();
    }

    // Frota: as multas de uma situação de todos os carros da locadora numa consulta só (carro sem nenhuma fica fora)
    @Query("select m.automovel.id as automovelId, count(m) as quantas from Multa m "
            + "where m.automovel.locadora.id = :locadoraId and m.situacao = :situacao group by m.automovel.id")
    List<ContagemPorCarro> contarPorCarro(@Param("locadoraId") Long locadoraId,
            @Param("situacao") SituacaoMulta situacao);

    // Carro com multa (de qualquer situação) tem histórico: ao "excluir", só é desativado
    boolean existsByAutomovelId(Long automovelId);
}

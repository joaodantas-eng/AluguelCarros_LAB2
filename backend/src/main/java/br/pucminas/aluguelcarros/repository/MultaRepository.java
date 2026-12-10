package br.pucminas.aluguelcarros.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

    // Usado ao excluir o carro (só acontece sem pedidos), antes da chave estrangeira reclamar
    @Modifying
    @Query("delete from Multa m where m.automovel.id = :automovelId")
    void apagarTodasDoCarro(@Param("automovelId") Long automovelId);
}

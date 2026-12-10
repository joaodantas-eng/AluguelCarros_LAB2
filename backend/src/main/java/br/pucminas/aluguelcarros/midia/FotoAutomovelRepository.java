package br.pucminas.aluguelcarros.midia;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FotoAutomovelRepository extends JpaRepository<FotoAutomovel, Long> {

    /** Só o necessário para listar: nunca os bytes. */
    interface Resumo {
        Long getId();
        Long getAutomovelId();
        int getOrdem();
    }

    // O slug da locadora entra na própria consulta: foto de outra locadora simplesmente não é encontrada.
    // Carro desativado ou locadora inativa também não: a foto pública some junto com a vitrine.
    Optional<FotoAutomovel> findByIdAndAutomovelLocadoraSlugAndAutomovelAtivoTrueAndAutomovelLocadoraAtivaTrue(
            Long id, String slug);

    // Para a equipe: a foto tem de ser do carro pedido e o carro, da locadora do token. Carro desativado também vale.
    Optional<FotoAutomovel> findByIdAndAutomovelIdAndAutomovelLocadoraId(Long id, Long automovelId, Long locadoraId);

    @Query("""
            select f.id as id, f.automovel.id as automovelId, f.ordem as ordem
              from FotoAutomovel f
             where f.automovel.id in :automovelIds and f.automovel.locadora.slug = :slug
             order by f.automovel.id, f.ordem, f.id
            """)
    List<Resumo> resumosDosCarros(@Param("automovelIds") Collection<Long> automovelIds, @Param("slug") String slug);

    @Query("select f.id as id, f.automovel.id as automovelId, f.ordem as ordem from FotoAutomovel f "
            + "where f.automovel.id = :automovelId order by f.ordem, f.id")
    List<Resumo> resumosDoCarro(@Param("automovelId") Long automovelId);

    boolean existsByAutomovelLocadoraId(Long locadoraId);

    long countByAutomovelId(Long automovelId);

    @Modifying
    @Query("update FotoAutomovel f set f.ordem = :ordem where f.id = :id")
    void mudarOrdem(@Param("id") Long id, @Param("ordem") int ordem);

    @Modifying
    @Query("delete from FotoAutomovel f where f.id = :id and f.automovel.id = :automovelId")
    int apagarDoCarro(@Param("id") Long id, @Param("automovelId") Long automovelId);

    // Usado ao excluir o carro, antes da chave estrangeira reclamar
    @Modifying
    @Query("delete from FotoAutomovel f where f.automovel.id = :automovelId")
    void apagarTodasDoCarro(@Param("automovelId") Long automovelId);
}

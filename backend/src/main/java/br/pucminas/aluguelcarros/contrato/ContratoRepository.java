package br.pucminas.aluguelcarros.contrato;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.aluguelcarros.model.StatusPedido;
import jakarta.persistence.LockModeType;

public interface ContratoRepository extends JpaRepository<ContratoLocacao, Long> {

    Optional<ContratoLocacao> findByPedidoId(Long pedidoId);

    Optional<ContratoLocacao> findByLocadoraIdAndPedidoId(Long locadoraId, Long pedidoId);

    boolean existsByCodigo(String codigo);

    boolean existsByPedidoId(Long pedidoId);

    /**
     * Contrato do pedido com a linha travada até o fim da transação (select ... for update):
     * dois envios ao mesmo tempo esperam um pelo outro, e o segundo já vê a situação gravada pelo primeiro.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ContratoLocacao c where c.pedido.id = :pedidoId")
    Optional<ContratoLocacao> travarPorPedido(@Param("pedidoId") Long pedidoId);

    // Projeção sem os bytea: o @Basic(LAZY) não tem efeito sem bytecode enhancement
    @Query("""
            select new br.pucminas.aluguelcarros.contrato.ResumoContrato(c.id, c.pedido.id, c.situacao, c.codigo, c.hashFinal,
                   c.clienteNome, c.clienteCpf, c.conferidoPorCodigo)
              from ContratoLocacao c
             where c.pedido.id in :pedidoIds
            """)
    List<ResumoContrato> findByPedidoIdIn(@Param("pedidoIds") Collection<Long> pedidoIds);

    @Query("""
            select new br.pucminas.aluguelcarros.contrato.ResumoContrato(c.id, c.pedido.id, c.situacao, c.codigo, c.hashFinal,
                   c.clienteNome, c.clienteCpf, c.conferidoPorCodigo)
              from ContratoLocacao c
             where c.pedido.id = :pedidoId
            """)
    Optional<ResumoContrato> resumoDoPedido(@Param("pedidoId") Long pedidoId);

    /** Resumos de uma página de pedidos numa consulta só (sem uma consulta por pedido). */
    default Map<Long, ResumoContrato> resumosPorPedido(Collection<Long> pedidoIds) {
        if (pedidoIds.isEmpty()) {
            return Map.of();
        }
        return findByPedidoIdIn(pedidoIds).stream()
                .collect(Collectors.toMap(ResumoContrato::pedidoId, Function.identity()));
    }

    // ---------- cancelamento, devolução, exclusão de conta e guarda (sem carregar os PDFs) ----------

    @Modifying
    @Query("delete from ContratoLocacao c where c.pedido.id in :pedidoIds and c.situacao in :situacoes")
    int apagarDosPedidos(@Param("pedidoIds") Collection<Long> pedidoIds,
            @Param("situacoes") Collection<SituacaoContrato> situacoes);

    @Modifying
    @Query("delete from ContratoLocacao c where c.pedido.id in :pedidoIds")
    int apagarTodosDosPedidos(@Param("pedidoIds") Collection<Long> pedidoIds);

    @Modifying
    @Query("update ContratoLocacao c set c.guardarAte = :data where c.pedido.id = :pedidoId and c.situacao in :situacoes")
    int guardarAte(@Param("pedidoId") Long pedidoId, @Param("situacoes") Collection<SituacaoContrato> situacoes,
            @Param("data") LocalDate data);

    // Contrato assinado antes de existir a data de guarda: recebe uma na exclusão da conta
    @Modifying
    @Query("update ContratoLocacao c set c.guardarAte = :data where c.pedido.id = :pedidoId and c.guardarAte is null")
    int guardarAteSeVazio(@Param("pedidoId") Long pedidoId, @Param("data") LocalDate data);

    /** Pedidos sem cliente (conta excluída) cujos contratos venceram a guarda. */
    @Query("select c.pedido.id from ContratoLocacao c where c.guardarAte < :hoje and c.pedido.cliente is null")
    List<Long> pedidosOrfaosVencidos(@Param("hoje") LocalDate hoje);

    @Modifying
    @Query("delete from ContratoLocacao c where c.guardarAte < :hoje")
    int apagarVencidos(@Param("hoje") LocalDate hoje);

    /** Contratos que não chegaram a ser assinados por todos, em pedidos que já não estão aprovados. */
    @Modifying
    @Query("""
            delete from ContratoLocacao c
             where c.situacao in :situacoes
               and c.pedido.id in (select p.id from PedidoAluguel p where p.status in :statusEncerrados)
            """)
    int apagarDePedidosEncerrados(@Param("situacoes") Collection<SituacaoContrato> situacoes,
            @Param("statusEncerrados") Collection<StatusPedido> statusEncerrados);

    // ---------- busca da equipe ----------

    /**
     * Contratos assinados da locadora, retirada mais recente primeiro. Com busca: número do pedido (exato),
     * CPF (exato, só dígitos), nome (contém, sem diferenciar maiúscula) ou placa (sem diferenciar maiúscula).
     */
    @Query(value = """
            select new br.pucminas.aluguelcarros.contrato.ContratoResumoResponse(p.id, c.codigo, c.situacao,
                   c.clienteNome, c.clienteCpf, case when p.cliente is null then true else false end,
                   a.placa, concat(a.marca, ' ', a.modelo), p.retirada, c.hashFinal)
              from ContratoLocacao c join c.pedido p join p.automovel a
             where c.locadoraId = :locadoraId and c.situacao in :situacoes
               and (:todos = true or p.id = :pedidoId or c.clienteCpf = :cpf
                    or lower(c.clienteNome) like :nome escape '!' or upper(a.placa) = :placa)
             order by p.retirada desc, p.id desc
            """, countQuery = """
            select count(c)
              from ContratoLocacao c join c.pedido p join p.automovel a
             where c.locadoraId = :locadoraId and c.situacao in :situacoes
               and (:todos = true or p.id = :pedidoId or c.clienteCpf = :cpf
                    or lower(c.clienteNome) like :nome escape '!' or upper(a.placa) = :placa)
            """)
    Page<ContratoResumoResponse> buscar(@Param("locadoraId") Long locadoraId,
            @Param("situacoes") Collection<SituacaoContrato> situacoes, @Param("todos") boolean todos,
            @Param("pedidoId") Long pedidoId, @Param("cpf") String cpf, @Param("nome") String nome,
            @Param("placa") String placa, Pageable pagina);
}

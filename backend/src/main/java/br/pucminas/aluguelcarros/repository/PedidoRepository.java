package br.pucminas.aluguelcarros.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.query.Param;

import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import jakarta.persistence.LockModeType;

public interface PedidoRepository extends JpaRepository<PedidoAluguel, Long>, JpaSpecificationExecutor<PedidoAluguel> {

    /** Quantos pedidos (de qualquer status) cada carro já teve. */
    interface ContagemPorCarro {
        Long getAutomovelId();
        long getTotal();
    }

    List<PedidoAluguel> findByAutomovelIdAndStatusIn(Long automovelId, Collection<StatusPedido> status);

    // Uma consulta só para uma página de carros da vitrine (quem agrupa por carro é o chamador)
    List<PedidoAluguel> findByAutomovelIdInAndStatusIn(Collection<Long> automovelIds, Collection<StatusPedido> status);

    // Pedidos que seguram um carro: os ativos e os devolvidos cuja devolução real é de inicioDaBusca em diante
    // (um devolvido mais antigo já não segura nada, e fica fora da consulta em vez de ser descartado depois)
    @Query("select p from PedidoAluguel p where p.automovel.id = :automovelId and (p.status in :ativos "
            + "or (p.status = :devolvido and p.devolucaoReal >= :inicioDaBusca))")
    List<PedidoAluguel> ocupantesDoCarro(@Param("automovelId") Long automovelId,
            @Param("ativos") Collection<StatusPedido> ativos, @Param("devolvido") StatusPedido devolvido,
            @Param("inicioDaBusca") LocalDateTime inicioDaBusca);

    // O mesmo para uma página de carros da vitrine, numa consulta só (quem agrupa por carro é o chamador)
    @Query("select p from PedidoAluguel p where p.automovel.id in :automovelIds and (p.status in :ativos "
            + "or (p.status = :devolvido and p.devolucaoReal >= :inicioDaBusca))")
    List<PedidoAluguel> ocupantesDosCarros(@Param("automovelIds") Collection<Long> automovelIds,
            @Param("ativos") Collection<StatusPedido> ativos, @Param("devolvido") StatusPedido devolvido,
            @Param("inicioDaBusca") LocalDateTime inicioDaBusca);

    /** Quantos pedidos cada cliente já fez. */
    interface ContagemPorCliente {
        Long getClienteId();
        long getTotal();
    }

    // Uma consulta para os clientes de uma página (cliente sem pedido não aparece: conta zero)
    @Query("select p.cliente.id as clienteId, count(p) as total from PedidoAluguel p "
            + "where p.cliente.id in :clienteIds group by p.cliente.id")
    List<ContagemPorCliente> contarPorCliente(@Param("clienteIds") Collection<Long> clienteIds);

    @Query("select p.automovel.id as automovelId, count(p) as total from PedidoAluguel p "
            + "where p.locadora.id = :locadoraId group by p.automovel.id")
    List<ContagemPorCarro> contarPorCarro(@Param("locadoraId") Long locadoraId);

    /** Faturamento e quantidade de aluguéis devolvidos num período (uma linha só). */
    interface TotalDevolvido {
        BigDecimal getFaturamento();
        long getAlugueis();
    }

    /** Um aluguel que toca o período do relatório, só com o que a conta de dias precisa. */
    interface AluguelDoPeriodo {
        Long getAutomovelId();
        LocalDateTime getRetirada();
        LocalDateTime getFim();
    }

    // Relatório: soma o total (já com desconto) e os extras dos DEVOLVIDO com devolução real em [inicio, fim)
    @Query("select coalesce(sum(p.valorTotal + p.valorExtras), 0) as faturamento, count(p) as alugueis "
            + "from PedidoAluguel p where p.locadora.id = :locadoraId and p.status = :devolvido "
            + "and p.devolucaoReal >= :inicio and p.devolucaoReal < :fim")
    TotalDevolvido totalDevolvido(@Param("locadoraId") Long locadoraId, @Param("devolvido") StatusPedido devolvido,
            @Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim);

    // Relatório: aluguéis que cruzam [inicio, fim). O fim é a devolução real (DEVOLVIDO) ou a prevista (os outros)
    @Query("select p.automovel.id as automovelId, p.retirada as retirada, "
            + "(case when p.status = :devolvido and p.devolucaoReal is not null then p.devolucaoReal else p.devolucao end) as fim "
            + "from PedidoAluguel p where p.locadora.id = :locadoraId and p.status in :status and p.retirada < :fimDoPeriodo "
            + "and (case when p.status = :devolvido and p.devolucaoReal is not null then p.devolucaoReal else p.devolucao end) > :inicio")
    List<AluguelDoPeriodo> alugueisQueCruzam(@Param("locadoraId") Long locadoraId,
            @Param("status") Collection<StatusPedido> status, @Param("devolvido") StatusPedido devolvido,
            @Param("inicio") LocalDateTime inicio, @Param("fimDoPeriodo") LocalDateTime fimDoPeriodo);

    /** Um pedido na agenda da frota, só com o que a faixa precisa. */
    interface PedidoDaAgenda {
        Long getId();
        Long getAutomovelId();
        StatusPedido getStatus();
        String getCliente();
        LocalDateTime getRetirada();
        LocalDateTime getDevolucao();
        LocalDateTime getDevolucaoReal();
    }

    // Agenda: pedidos dos carros ativos que começam antes do fim do período. O corte pelo fim (devolução prevista,
    // devolução real ou "agora" do atrasado) é feito por quem chama; aqui só sai o que certamente não cruza
    @Query("select p.id as id, p.automovel.id as automovelId, p.status as status, c.nome as cliente, "
            + "p.retirada as retirada, p.devolucao as devolucao, p.devolucaoReal as devolucaoReal "
            + "from PedidoAluguel p left join p.cliente c "
            + "where p.locadora.id = :locadoraId and p.automovel.ativo = true and p.retirada < :fim and ("
            + "(p.status in :semRetirada and p.devolucao > :inicio) "
            + "or p.status = :retirado "
            + "or (p.status = :devolvido and p.devolucaoReal > :inicio))")
    List<PedidoDaAgenda> pedidosDaAgenda(@Param("locadoraId") Long locadoraId,
            @Param("semRetirada") Collection<StatusPedido> semRetirada, @Param("retirado") StatusPedido retirado,
            @Param("devolvido") StatusPedido devolvido, @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim);

    /** Os maiores km de retirada e de devolução de um carro; o km atual é o maior dos dois (nulos sem registro). */
    interface KmDoCarro {
        Long getAutomovelId();
        Integer getMaiorRetirada();
        Integer getMaiorDevolucao();
    }

    // Km atual de um carro: uma linha só, com os máximos (nulos quando nenhum pedido tem km)
    @Query("select p.automovel.id as automovelId, max(p.kmRetirada) as maiorRetirada, "
            + "max(p.kmDevolucao) as maiorDevolucao from PedidoAluguel p where p.automovel.id = :automovelId "
            + "group by p.automovel.id")
    Optional<KmDoCarro> kmDoCarro(@Param("automovelId") Long automovelId);

    // Km atual de todos os carros da locadora numa consulta só (resumo do dia)
    @Query("select p.automovel.id as automovelId, max(p.kmRetirada) as maiorRetirada, "
            + "max(p.kmDevolucao) as maiorDevolucao from PedidoAluguel p where p.automovel.locadora.id = :locadoraId "
            + "and (p.kmRetirada is not null or p.kmDevolucao is not null) group by p.automovel.id")
    List<KmDoCarro> kmDosCarros(@Param("locadoraId") Long locadoraId);

    // Multa: o pedido em que o carro estava com um cliente na hora da infração. Os instantes exatos da retirada e
    // da devolução real contam como dentro; um pedido ainda RETIRADO vale até agora
    @EntityGraph(attributePaths = {"cliente"})
    @Query("select p from PedidoAluguel p where p.automovel.id = :automovelId and p.status in :status "
            + "and p.retirada <= :infracao and (p.devolucaoReal >= :infracao "
            + "or (p.devolucaoReal is null and p.status = :retirado and :agora >= :infracao)) "
            + "order by p.retirada desc, p.id desc")
    List<PedidoAluguel> pedidosNaHora(@Param("automovelId") Long automovelId,
            @Param("status") Collection<StatusPedido> status, @Param("retirado") StatusPedido retirado,
            @Param("infracao") LocalDateTime infracao, @Param("agora") LocalDateTime agora);

    Optional<PedidoAluguel> findByIdAndLocadoraId(Long id, Long locadoraId);

    // Trava a linha do pedido até o fim da transação (vistoria: dois envios ao mesmo tempo não passam do limite
    // nem repetem a ordem). Pedido de outra locadora não é encontrado.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PedidoAluguel p where p.id = :id and p.locadora.id = :locadoraId")
    Optional<PedidoAluguel> travarDaLocadora(@Param("id") Long id, @Param("locadoraId") Long locadoraId);

    Optional<PedidoAluguel> findByIdAndClienteId(Long id, Long clienteId);

    // Lista filtrada (busca por cliente combinada com status ou dia), já com cliente e carro da página
    @Override
    @EntityGraph(attributePaths = {"cliente", "automovel"})
    Page<PedidoAluguel> findAll(Specification<PedidoAluguel> filtro, Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "automovel"})
    Page<PedidoAluguel> findByLocadoraId(Long locadoraId, Pageable pageable);

    // Busca pelo número do pedido (uma página com ele ou vazia, nunca de outra locadora)
    @EntityGraph(attributePaths = {"cliente", "automovel"})
    Page<PedidoAluguel> findByLocadoraIdAndId(Long locadoraId, Long id, Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "automovel"})
    Page<PedidoAluguel> findByLocadoraIdAndStatusIn(Long locadoraId, Collection<StatusPedido> status, Pageable pageable);

    // Painel do dia: pedidos com retirada (ou devolução) dentro de [inicio, fim), o dia de hoje
    @EntityGraph(attributePaths = {"cliente", "automovel"})
    Page<PedidoAluguel> findByLocadoraIdAndStatusAndRetiradaGreaterThanEqualAndRetiradaLessThan(Long locadoraId,
            StatusPedido status, LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "automovel"})
    Page<PedidoAluguel> findByLocadoraIdAndStatusAndDevolucaoGreaterThanEqualAndDevolucaoLessThan(Long locadoraId,
            StatusPedido status, LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    long countByLocadoraIdAndStatusAndRetiradaGreaterThanEqualAndRetiradaLessThan(Long locadoraId,
            StatusPedido status, LocalDateTime inicio, LocalDateTime fim);

    long countByLocadoraIdAndStatusAndDevolucaoGreaterThanEqualAndDevolucaoLessThan(Long locadoraId,
            StatusPedido status, LocalDateTime inicio, LocalDateTime fim);

    long countByLocadoraIdAndStatus(Long locadoraId, StatusPedido status);

    @EntityGraph(attributePaths = {"cliente", "automovel"})
    List<PedidoAluguel> findByClienteIdOrderByIdDesc(Long clienteId);

    boolean existsByAutomovelId(Long automovelId);

    long countByClienteId(Long clienteId);

    long countByClienteIdAndStatus(Long clienteId, StatusPedido status);

    boolean existsByClienteIdAndStatusIn(Long clienteId, Collection<StatusPedido> status);
}

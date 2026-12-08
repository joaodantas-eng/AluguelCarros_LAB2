package br.pucminas.aluguelcarros.locadora;

import java.time.LocalDate;
import java.util.List;

/**
 * Agenda da frota: os carros ativos (por número da frota) e as faixas de cada um no período.
 * As datas de uma faixa são o primeiro e o último dia ocupado, já cortados nas bordas do período.
 */
public record AgendaResponse(LocalDate inicio, int dias, List<CarroDaAgenda> carros) {

    public record CarroDaAgenda(Long automovelId, String carro, Integer numeroFrota, String placa,
            List<Faixa> faixas) {
    }

    /** tipo PEDIDO (com pedidoId, status e cliente) ou BLOQUEIO (com motivo). */
    public record Faixa(String tipo, Long pedidoId, String status, String cliente, LocalDate inicio, LocalDate fim,
            boolean atrasado, String motivo) {
    }
}

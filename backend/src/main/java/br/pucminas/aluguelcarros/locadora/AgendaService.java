package br.pucminas.aluguelcarros.locadora;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.AutomovelRepository.CarroDaAgenda;
import br.pucminas.aluguelcarros.repository.BloqueioRepository;
import br.pucminas.aluguelcarros.repository.BloqueioRepository.BloqueioDaAgenda;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository.PedidoDaAgenda;
import br.pucminas.aluguelcarros.vitrine.NomeVeiculo;

/**
 * Agenda da frota. Três consultas, sem importar quantos carros ou pedidos existam: os carros ativos,
 * os pedidos e os bloqueios do período.
 *
 * Entram os pedidos EM_ANALISE, APROVADO e RETIRADO que cruzam o período (até a devolução prevista) e os
 * DEVOLVIDO até a devolução real. Um RETIRADO cuja devolução prevista já passou vai até agora, com "atrasado".
 * A regra do dia é a do relatório: um dia conta quando o carro está ocupado em qualquer momento dele, e um fim
 * exatamente à meia-noite não conta o dia. Faixas que começam antes ou terminam depois do período são cortadas.
 */
@Service
public class AgendaService {

    public static final int DIAS_MINIMO = 7;
    public static final int DIAS_MAXIMO = 31;
    static final LocalDate PRIMEIRO_DIA_ACEITO = LocalDate.of(2000, 1, 1);
    static final LocalDate ULTIMO_DIA_ACEITO = LocalDate.of(2100, 12, 31);

    private static final EnumSet<StatusPedido> SEM_RETIRADA = EnumSet.of(StatusPedido.EM_ANALISE, StatusPedido.APROVADO);

    private final AutomovelRepository automoveis;
    private final PedidoRepository pedidos;
    private final BloqueioRepository bloqueios;
    private final Clock relogio;

    public AgendaService(AutomovelRepository automoveis, PedidoRepository pedidos, BloqueioRepository bloqueios,
            Clock relogio) {
        this.automoveis = automoveis;
        this.pedidos = pedidos;
        this.bloqueios = bloqueios;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public AgendaResponse agenda(Long locadoraId, LocalDate inicioPedido, int dias) {
        // Datas absurdas estouram a conta de dias (erro 500): barradas antes, com a mesma frase
        if (dias < 1 || dias > 62) {
            throw new RegraNegocioException("Escolha um período de 1 a 62 dias.");
        }
        if (inicioPedido != null
                && (inicioPedido.isBefore(PRIMEIRO_DIA_ACEITO) || inicioPedido.isAfter(ULTIMO_DIA_ACEITO))) {
            throw new RegraNegocioException("Escolha uma data entre 2000 e 2100.");
        }
        if (dias < DIAS_MINIMO || dias > DIAS_MAXIMO) {
            throw new RegraNegocioException("A agenda mostra de " + DIAS_MINIMO + " a " + DIAS_MAXIMO + " dias");
        }
        LocalDateTime agora = LocalDateTime.now(relogio);
        LocalDate primeiroDia = inicioPedido != null ? inicioPedido : agora.toLocalDate();
        LocalDate ultimoDia = primeiroDia.plusDays(dias - 1L);
        LocalDateTime inicio = primeiroDia.atStartOfDay();
        LocalDateTime fim = primeiroDia.plusDays(dias).atStartOfDay();

        List<CarroDaAgenda> carros = automoveis.carrosAtivosDaAgenda(locadoraId);
        List<PedidoDaAgenda> doPeriodo = pedidos.pedidosDaAgenda(locadoraId, SEM_RETIRADA, StatusPedido.RETIRADO,
                StatusPedido.DEVOLVIDO, inicio, fim);
        List<BloqueioDaAgenda> bloqueados = bloqueios.bloqueiosDaAgenda(locadoraId, inicio, fim);

        Map<Long, List<AgendaResponse.Faixa>> faixasPorCarro = new HashMap<>();
        for (PedidoDaAgenda p : doPeriodo) {
            boolean atrasado = p.getStatus() == StatusPedido.RETIRADO && p.getDevolucao().isBefore(agora);
            LocalDateTime termino = atrasado ? agora
                    : p.getStatus() == StatusPedido.DEVOLVIDO ? p.getDevolucaoReal() : p.getDevolucao();
            Periodo periodo = cortar(p.getRetirada(), termino, primeiroDia, ultimoDia);
            if (periodo != null) {
                faixasPorCarro.computeIfAbsent(p.getAutomovelId(), id -> new ArrayList<>())
                        .add(new AgendaResponse.Faixa("PEDIDO", p.getId(), p.getStatus().name(), p.getCliente(),
                                periodo.de(), periodo.ate(), atrasado, null));
            }
        }
        for (BloqueioDaAgenda b : bloqueados) {
            Periodo periodo = cortar(b.getInicio(), b.getFim(), primeiroDia, ultimoDia);
            if (periodo != null) {
                faixasPorCarro.computeIfAbsent(b.getAutomovelId(), id -> new ArrayList<>())
                        .add(new AgendaResponse.Faixa("BLOQUEIO", null, null, null, periodo.de(), periodo.ate(), false,
                                b.getMotivo()));
            }
        }

        List<AgendaResponse.CarroDaAgenda> resposta = carros.stream().map(c -> {
            List<AgendaResponse.Faixa> faixas = new ArrayList<>(faixasPorCarro.getOrDefault(c.getId(), List.of()));
            faixas.sort(Comparator.comparing(AgendaResponse.Faixa::inicio).thenComparing(AgendaResponse.Faixa::fim));
            return new AgendaResponse.CarroDaAgenda(c.getId(),
                    NomeVeiculo.marca(c.getMarca()) + " " + NomeVeiculo.modelo(c.getModelo()), c.getNumeroFrota(),
                    c.getPlaca(), faixas);
        }).toList();

        return new AgendaResponse(primeiroDia, dias, resposta);
    }

    private record Periodo(LocalDate de, LocalDate ate) {
    }

    // Primeiro e último dia ocupados, cortados no período; null quando não sobra nenhum dia dentro dele
    private static Periodo cortar(LocalDateTime comeco, LocalDateTime termino, LocalDate primeiroDia,
            LocalDate ultimoDia) {
        LocalDateTime fim = termino.isBefore(comeco) ? comeco : termino;
        LocalDate primeiro = comeco.toLocalDate();
        LocalDate ultimo = fim.isAfter(comeco) && fim.toLocalTime().equals(LocalTime.MIDNIGHT)
                ? fim.toLocalDate().minusDays(1) : fim.toLocalDate();
        LocalDate de = primeiro.isBefore(primeiroDia) ? primeiroDia : primeiro;
        LocalDate ate = ultimo.isAfter(ultimoDia) ? ultimoDia : ultimo;
        return ate.isBefore(de) ? null : new Periodo(de, ate);
    }
}

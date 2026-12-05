package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.BitSet;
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
import br.pucminas.aluguelcarros.repository.AutomovelRepository.CarroDoRelatorio;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository.AluguelDoPeriodo;
import br.pucminas.aluguelcarros.repository.PedidoRepository.TotalDevolvido;
import br.pucminas.aluguelcarros.vitrine.NomeVeiculo;

/**
 * Relatório do mês. Três consultas, sem importar quantos carros ou pedidos existam:
 * os carros ativos, o total dos devolvidos no mês e os aluguéis que cruzam o mês.
 *
 * Regra do dia alugado: um dia do calendário conta quando o carro está com o cliente em qualquer momento dele.
 * Retirada às 10h do dia 5 e devolução às 9h do dia 7 contam os dias 5, 6 e 7; devolução exatamente à meia-noite
 * não conta o dia da devolução. Dois aluguéis no mesmo dia (devolve de manhã, retira à tarde) contam o dia uma vez.
 */
@Service
public class RelatorioService {

    private static final EnumSet<StatusPedido> QUE_OCUPAM =
            EnumSet.of(StatusPedido.APROVADO, StatusPedido.RETIRADO, StatusPedido.DEVOLVIDO);

    private final PedidoRepository pedidos;
    private final AutomovelRepository automoveis;

    public RelatorioService(PedidoRepository pedidos, AutomovelRepository automoveis) {
        this.pedidos = pedidos;
        this.automoveis = automoveis;
    }

    @Transactional(readOnly = true)
    public RelatorioResponse relatorio(Long locadoraId, int ano, int mes) {
        if (ano < 2000 || ano > 2100 || mes < 1 || mes > 12) {
            throw new RegraNegocioException("Escolha um mês e um ano válidos");
        }
        LocalDate primeiroDia = LocalDate.of(ano, mes, 1);
        LocalDateTime inicio = primeiroDia.atStartOfDay();
        LocalDateTime fim = primeiroDia.plusMonths(1).atStartOfDay();
        int diasDoMes = primeiroDia.lengthOfMonth();

        List<CarroDoRelatorio> carros = automoveis.carrosAtivosDoRelatorio(locadoraId);
        TotalDevolvido total = pedidos.totalDevolvido(locadoraId, StatusPedido.DEVOLVIDO, inicio, fim);
        List<AluguelDoPeriodo> alugueis = pedidos.alugueisQueCruzam(locadoraId, QUE_OCUPAM, StatusPedido.DEVOLVIDO,
                inicio, fim);

        // Um BitSet por carro: o dia do mês (0 a 30) alugado
        Map<Long, BitSet> diasPorCarro = new HashMap<>();
        for (AluguelDoPeriodo a : alugueis) {
            marcarDias(diasPorCarro.computeIfAbsent(a.getAutomovelId(), id -> new BitSet(diasDoMes)),
                    a.getRetirada(), a.getFim(), primeiroDia, diasDoMes);
        }

        List<RelatorioResponse.OcupacaoDoCarro> ocupacao = carros.stream().map(c -> {
            BitSet dias = diasPorCarro.get(c.getId());
            int alugados = dias == null ? 0 : dias.cardinality();
            BigDecimal percentual = BigDecimal.valueOf(alugados * 100L).divide(BigDecimal.valueOf(diasDoMes), 1,
                    RoundingMode.HALF_UP);
            return new RelatorioResponse.OcupacaoDoCarro(c.getId(),
                    NomeVeiculo.marca(c.getMarca()) + " " + NomeVeiculo.modelo(c.getModelo()), c.getNumeroFrota(),
                    alugados, percentual);
        }).sorted(Comparator.comparingInt(RelatorioResponse.OcupacaoDoCarro::diasAlugados).reversed()
                .thenComparing(RelatorioResponse.OcupacaoDoCarro::numeroFrota)).toList();

        return new RelatorioResponse(total.getFaturamento().setScale(2, RoundingMode.HALF_UP), total.getAlugueis(),
                ocupacao);
    }

    private static void marcarDias(BitSet dias, LocalDateTime retirada, LocalDateTime devolucao, LocalDate primeiroDia,
            int diasDoMes) {
        LocalDateTime fim = devolucao.isBefore(retirada) ? retirada : devolucao;
        LocalDate primeiro = retirada.toLocalDate();
        LocalDate ultimo = fim.isAfter(retirada) && fim.toLocalTime().equals(LocalTime.MIDNIGHT)
                ? fim.toLocalDate().minusDays(1) : fim.toLocalDate();
        LocalDate ultimoDoMes = primeiroDia.plusDays(diasDoMes - 1L);
        LocalDate de = primeiro.isBefore(primeiroDia) ? primeiroDia : primeiro;
        LocalDate ate = ultimo.isAfter(ultimoDoMes) ? ultimoDoMes : ultimo;
        for (LocalDate d = de; !d.isAfter(ate); d = d.plusDays(1)) {
            dias.set(d.getDayOfMonth() - 1);
        }
    }
}

package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;
import java.util.List;

/** Relatório do mês: faturamento, aluguéis devolvidos e a ocupação de cada carro ativo (maior primeiro). */
public record RelatorioResponse(BigDecimal faturamento, long alugueis, List<OcupacaoDoCarro> ocupacao) {

    public record OcupacaoDoCarro(Long automovelId, String carro, Integer numeroFrota, int diasAlugados,
            BigDecimal percentual) {
    }
}

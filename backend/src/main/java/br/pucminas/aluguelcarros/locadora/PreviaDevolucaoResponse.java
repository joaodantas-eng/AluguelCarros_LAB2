package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;

import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.regras.Extras;

/**
 * Prévia da devolução, antes de confirmar: o km rodado (nulo sem os dois km) e os extras calculados com as
 * regras gravadas no pedido (o mesmo cálculo de regras.Extras). Nada é gravado.
 */
public record PreviaDevolucaoResponse(Integer kmRodado, Integer kmExcedente, BigDecimal valorKmExtra,
        Integer horasAtraso, BigDecimal valorAtraso, BigDecimal valorExtras, BigDecimal totalGeral) {

    static PreviaDevolucaoResponse de(PedidoAluguel pedido, Integer kmDevolucao, Extras extras) {
        Integer rodado = pedido.getKmRetirada() == null || kmDevolucao == null
                ? null : kmDevolucao - pedido.getKmRetirada();
        return new PreviaDevolucaoResponse(rodado, extras.kmExcedente(), extras.valorKmExtra(), extras.horasAtraso(),
                extras.valorAtraso(), extras.valorExtras(), pedido.getValorTotal().add(extras.valorExtras()));
    }
}

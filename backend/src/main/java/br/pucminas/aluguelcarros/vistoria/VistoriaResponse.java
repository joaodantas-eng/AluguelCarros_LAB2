package br.pucminas.aluguelcarros.vistoria;

import java.time.LocalDateTime;
import java.util.List;

import br.pucminas.aluguelcarros.model.StatusPedido;

/**
 * A vistoria de um pedido: as fotos dos dois momentos e o que o front precisa para saber o que ainda pode ser
 * apagado. {@code apagarDevolucaoAte} é a devolução real mais 48 horas (nulo enquanto não houver devolução).
 */
public record VistoriaResponse(Long pedidoId, StatusPedido status, LocalDateTime devolucaoReal,
        LocalDateTime apagarDevolucaoAte, List<FotoVistoriaResponse> fotos) {
}

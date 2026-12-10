package br.pucminas.aluguelcarros.vistoria;

import java.time.LocalDateTime;
import java.util.List;

import br.pucminas.aluguelcarros.model.StatusPedido;

/**
 * A vistoria de um pedido: as fotos dos dois momentos e o que o front precisa para saber o que ainda pode ser
 * apagado. {@code apagarDevolucaoAte} é a hora em que a devolução foi registrada mais 48 horas (nulo sem devolução
 * registrada, ou num pedido antigo sem essa hora: aí a vistoria já está fixa).
 */
public record VistoriaResponse(Long pedidoId, StatusPedido status, LocalDateTime devolucaoReal,
        LocalDateTime apagarDevolucaoAte, List<FotoVistoriaResponse> fotos) {
}

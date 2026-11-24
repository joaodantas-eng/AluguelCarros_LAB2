package br.pucminas.aluguelcarros.midia;

import java.util.List;

import jakarta.validation.constraints.NotNull;

/** Os ids das fotos do carro na nova ordem (da capa para o fim). */
public record OrdemFotosRequest(@NotNull(message = "Envie a ordem de todas as fotos do carro") List<Long> ids) {
}

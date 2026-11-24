package br.pucminas.aluguelcarros.vitrine;

import java.math.BigDecimal;

import br.pucminas.aluguelcarros.model.Categoria;

/** Quantos carros livres há numa categoria (nula em "todos") e a menor diária entre eles. */
public record CategoriaResumo(Categoria categoria, int livres, BigDecimal desdeDiaria) {
}

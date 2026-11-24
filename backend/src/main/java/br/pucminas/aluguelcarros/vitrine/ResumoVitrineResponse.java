package br.pucminas.aluguelcarros.vitrine;

import java.util.List;

/** Números da home da vitrine para um período: por categoria, no total e os carros mais alugados. */
public record ResumoVitrineResponse(List<CategoriaResumo> categorias, CategoriaResumo todos,
        List<AutomovelVitrineResponse> maisAlugados) {
}

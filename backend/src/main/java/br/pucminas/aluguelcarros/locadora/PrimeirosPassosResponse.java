package br.pucminas.aluguelcarros.locadora;

import java.util.List;

/** Os 5 passos da locadora nova; "oculto" quando o dono escondeu o cartão. */
public record PrimeirosPassosResponse(List<Passo> passos, int feitos, int total, boolean oculto) {

    public record Passo(String chave, boolean feito) {
    }
}

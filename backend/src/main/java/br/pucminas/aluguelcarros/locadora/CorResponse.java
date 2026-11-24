package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.model.CorLocadora;
import br.pucminas.aluguelcarros.vitrine.TemaResponse;

/** Uma cor da lista que o dono pode escolher. O código é o nome da enum, ex.: "PETROLEO". */
public record CorResponse(String codigo, String nome, TemaResponse tema) {

    static CorResponse de(CorLocadora c) {
        return new CorResponse(c.name(), c.nome(), TemaResponse.de(c));
    }
}

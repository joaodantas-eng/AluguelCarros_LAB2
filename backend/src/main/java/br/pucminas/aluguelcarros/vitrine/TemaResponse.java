package br.pucminas.aluguelcarros.vitrine;

import br.pucminas.aluguelcarros.model.CorLocadora;

/** As cores que o front aplica na vitrine e na área da locadora. */
public record TemaResponse(String brand, String brandDeep, String brandSoft, String onBrand2) {

    public static TemaResponse de(CorLocadora c) {
        return new TemaResponse(c.brand(), c.brandDeep(), c.brandSoft(), c.onBrand2());
    }
}

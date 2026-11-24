package br.pucminas.aluguelcarros.midia;

/** Foto de um carro como o front a recebe: o endereço público e a posição na galeria. */
public record FotoResponse(Long id, String url, int ordem) {

    static FotoResponse de(Long id, String slug, int ordem) {
        return new FotoResponse(id, "/api/l/" + slug + "/fotos/" + id, ordem);
    }
}

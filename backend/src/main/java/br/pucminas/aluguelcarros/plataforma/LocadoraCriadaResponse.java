package br.pucminas.aluguelcarros.plataforma;

/** A locadora nova e a senha provisória do dono, que só aparece nesta resposta. O toString esconde a senha. */
public record LocadoraCriadaResponse(LocadoraDaPlataformaResponse locadora, String senha) {

    @Override
    public String toString() {
        return "LocadoraCriadaResponse[locadora=" + locadora.id() + ", senha=oculta]";
    }
}

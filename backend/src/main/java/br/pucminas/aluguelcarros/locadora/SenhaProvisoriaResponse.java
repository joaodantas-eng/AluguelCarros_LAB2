package br.pucminas.aluguelcarros.locadora;

/** A senha provisória, que só aparece nesta resposta. O toString esconde o valor (nunca vai para log). */
public record SenhaProvisoriaResponse(String senha) {

    @Override
    public String toString() {
        return "SenhaProvisoriaResponse[senha=oculta]";
    }
}

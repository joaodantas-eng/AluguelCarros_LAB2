package br.pucminas.aluguelcarros.locadora;

/** O token novo devolvido depois da troca de senha: o antigo deixou de valer. */
public record NovoTokenResponse(String token) {

    @Override
    public String toString() {
        return "NovoTokenResponse[token=oculto]";
    }
}

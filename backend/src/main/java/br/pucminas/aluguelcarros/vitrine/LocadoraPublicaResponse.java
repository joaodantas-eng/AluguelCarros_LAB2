package br.pucminas.aluguelcarros.vitrine;

import br.pucminas.aluguelcarros.model.Locadora;

/** O que a vitrine mostra da locadora (sem CNPJ nem dados internos). */
public record LocadoraPublicaResponse(String nome, String slug, String corPrincipal, String logoUrl,
        String endereco, String telefone, String whatsapp, Integer intervaloEntreAlugueisDias) {

    public static LocadoraPublicaResponse de(Locadora l) {
        return new LocadoraPublicaResponse(l.getNome(), l.getSlug(), l.getCorPrincipal(), l.getLogoUrl(),
                l.getEndereco(), l.getTelefone(), l.getWhatsapp(), l.getIntervaloEntreAlugueisDias());
    }
}

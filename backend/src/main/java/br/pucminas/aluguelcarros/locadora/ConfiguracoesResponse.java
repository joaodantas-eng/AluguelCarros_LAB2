package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.model.Locadora;

/** Configurações da locadora. Slug e CNPJ aparecem só para leitura. */
public record ConfiguracoesResponse(String nome, String slug, String cnpj, String corPrincipal, String logoUrl,
        String endereco, String telefone, String whatsapp, Integer intervaloEntreAlugueisDias) {

    static ConfiguracoesResponse de(Locadora l) {
        return new ConfiguracoesResponse(l.getNome(), l.getSlug(), l.getCnpj(), l.getCorPrincipal(), l.getLogoUrl(),
                l.getEndereco(), l.getTelefone(), l.getWhatsapp(), l.getIntervaloEntreAlugueisDias());
    }
}

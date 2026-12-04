package br.pucminas.aluguelcarros.vitrine;

import java.time.ZoneOffset;

import br.pucminas.aluguelcarros.model.CorLocadora;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.ModoAprovacao;
import br.pucminas.aluguelcarros.regras.RegrasDoAluguel;

/**
 * O que a vitrine mostra da locadora (sem CNPJ nem dados internos).
 * corPrincipal continua na resposta (hex da marca) até o front passar a usar o tema.
 */
public record LocadoraPublicaResponse(String nome, String slug, String corPrincipal, String cor, TemaResponse tema,
        String logoUrl, String endereco, String telefone, String whatsapp, Integer intervaloEntreAlugueisDias,
        ModoAprovacao modoAprovacao, String regrasAluguel, RegrasDoAluguel regras) {

    public static LocadoraPublicaResponse de(Locadora l) {
        CorLocadora cor = corDe(l);
        return new LocadoraPublicaResponse(l.getNome(), l.getSlug(), cor.brand(), cor.name(), TemaResponse.de(cor),
                logoUrlDe(l), l.getEndereco(), l.getTelefone(), l.getWhatsapp(), l.getIntervaloEntreAlugueisDias(),
                l.getModoAprovacao(), l.getRegrasAluguel(), RegrasDoAluguel.daLocadora(l));
    }

    /** Cor da lista; um hex antigo ou desconhecido cai no azul padrão em vez de quebrar a resposta. */
    public static CorLocadora corDe(Locadora l) {
        return CorLocadora.porHex(l.getCorPrincipal()).orElse(CorLocadora.padrao());
    }

    /** Endereço do logo, com a data da última troca para o navegador renovar o cache; nulo sem logo. */
    public static String logoUrlDe(Locadora l) {
        if (l.getLogoTipo() == null || l.getLogoAtualizadoEm() == null) {
            return null;
        }
        return "/api/l/" + l.getSlug() + "/logo?v=" + l.getLogoAtualizadoEm().toEpochSecond(ZoneOffset.UTC);
    }
}

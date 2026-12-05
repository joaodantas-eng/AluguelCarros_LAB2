package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.contrato.ModeloContrato;
import br.pucminas.aluguelcarros.model.CorLocadora;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.ModoAprovacao;
import br.pucminas.aluguelcarros.regras.RegrasDoAluguel;
import br.pucminas.aluguelcarros.vitrine.LocadoraPublicaResponse;
import br.pucminas.aluguelcarros.vitrine.TemaResponse;

/**
 * Configurações da locadora. Slug e CNPJ aparecem só para leitura.
 * corPrincipal continua na resposta (hex da marca) até o front passar a usar o tema.
 */
public record ConfiguracoesResponse(String nome, String slug, String cnpj, String corPrincipal, String cor,
        TemaResponse tema, String logoUrl, String endereco, String telefone, String whatsapp,
        Integer intervaloEntreAlugueisDias, ModoAprovacao modoAprovacao, String regrasAluguel,
        boolean exigirContrato, String modeloContrato, boolean modeloContratoPadrao, RegrasDoAluguel regras,
        Integer descontoSemanaPct, Integer descontoMesPct, String chavePix) {

    static ConfiguracoesResponse de(Locadora l) {
        CorLocadora cor = LocadoraPublicaResponse.corDe(l);
        return new ConfiguracoesResponse(l.getNome(), l.getSlug(), l.getCnpj(), cor.brand(), cor.name(),
                TemaResponse.de(cor), LocadoraPublicaResponse.logoUrlDe(l), l.getEndereco(), l.getTelefone(),
                l.getWhatsapp(), l.getIntervaloEntreAlugueisDias(), l.getModoAprovacao(), l.getRegrasAluguel(),
                l.isExigirContrato(), l.getModeloContrato() == null ? ModeloContrato.padrao() : l.getModeloContrato(),
                l.getModeloContrato() == null, RegrasDoAluguel.daLocadora(l),
                l.getDescontoSemanaPct(), l.getDescontoMesPct(), l.getChavePix());
    }
}

package br.pucminas.aluguelcarros.vitrine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import br.pucminas.aluguelcarros.midia.FotoResponse;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.DocumentoExigido;

/**
 * Detalhe do carro na vitrine: os campos da lista (o total já com o desconto por período) mais fotos,
 * caução, itens incluídos, documentos exigidos e os adicionais ativos da locadora (a página do carro lista; a
 * revisão do pedido deixa escolher). Marca e modelo vêm simplificados. Nunca traz a placa.
 */
public record AutomovelDetalheResponse(Long id, Integer numeroFrota, String marca, String modelo, Integer ano,
        String cor, Categoria categoria, Cambio cambio, Integer lugares, Integer malas, BigDecimal valorDiaria,
        Integer quantidadeDiarias, BigDecimal valorTotal, Integer descontoPct, BigDecimal valorDesconto,
        Integer faixaDescontoDias, Boolean livre, LocalDate livreAPartirDe,
        List<DocumentoExigido> documentosExigidos, String observacaoDocumentos, List<String> fotos,
        BigDecimal caucao, List<String> itensIncluidos, boolean arCondicionado, String combustivel,
        boolean aprovacaoPropria, List<AdicionalPublicoResponse> adicionais) {

    static AutomovelDetalheResponse de(Automovel a, Disponibilidade d, List<FotoResponse> fotos,
            List<AdicionalPublicoResponse> adicionais) {
        return new AutomovelDetalheResponse(a.getId(), a.getNumeroFrota(), NomeVeiculo.marca(a.getMarca()),
                NomeVeiculo.modelo(a.getModelo()), a.getAno(), a.getCor(), a.getCategoria(), a.getCambio(),
                a.getLugares(), a.getMalas(), a.getValorDiaria(), d.quantidadeDiarias(), d.valorTotal(),
                d.descontoPct(), d.valorDesconto(), d.faixaDescontoDias(), d.livre(), d.livreAPartirDe(),
                a.getDocumentosExigidos().stream().sorted().toList(), a.getObservacaoDocumentos(),
                fotos.stream().map(FotoResponse::url).toList(), a.getCaucao(),
                List.copyOf(a.getItensIncluidos()), a.isArCondicionado(), a.getCombustivel(),
                a.isAprovacaoPropria(), adicionais);
    }
}

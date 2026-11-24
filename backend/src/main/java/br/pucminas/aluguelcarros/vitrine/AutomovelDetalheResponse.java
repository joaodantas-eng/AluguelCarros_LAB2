package br.pucminas.aluguelcarros.vitrine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.DocumentoExigido;

/** Detalhe do carro na vitrine: os campos da lista mais os documentos exigidos. Nunca traz a placa. */
public record AutomovelDetalheResponse(Long id, Integer numeroFrota, String marca, String modelo, Integer ano,
        String cor, Categoria categoria, Cambio cambio, Integer lugares, Integer malas, BigDecimal valorDiaria,
        Integer quantidadeDiarias, BigDecimal valorTotal, Boolean livre, LocalDate livreAPartirDe,
        List<DocumentoExigido> documentosExigidos, String observacaoDocumentos) {

    static AutomovelDetalheResponse de(Automovel a, Disponibilidade d) {
        return new AutomovelDetalheResponse(a.getId(), a.getNumeroFrota(), a.getMarca(), a.getModelo(), a.getAno(),
                a.getCor(), a.getCategoria(), a.getCambio(), a.getLugares(), a.getMalas(), a.getValorDiaria(),
                d.quantidadeDiarias(), d.valorTotal(), d.livre(), d.livreAPartirDe(),
                a.getDocumentosExigidos().stream().sorted().toList(), a.getObservacaoDocumentos());
    }
}

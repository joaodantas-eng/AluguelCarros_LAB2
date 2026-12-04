package br.pucminas.aluguelcarros.vitrine;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;

/**
 * Carro na lista da vitrine, com marca e modelo simplificados. Sem datas, quantidadeDiarias, valorTotal,
 * descontoPct, valorDesconto, faixaDescontoDias e livre vêm nulos. valorTotal já vem com o desconto por
 * período. livreAPartirDe só vem quando o carro está ocupado e tem previsão de volta.
 * capaUrl é a primeira foto da galeria, ou nulo se o carro não tem foto.
 */
public record AutomovelVitrineResponse(Long id, Integer numeroFrota, String marca, String modelo, Integer ano,
        String cor, Categoria categoria, Cambio cambio, Integer lugares, Integer malas, BigDecimal valorDiaria,
        Integer quantidadeDiarias, BigDecimal valorTotal, Integer descontoPct, BigDecimal valorDesconto,
        Integer faixaDescontoDias, Boolean livre, LocalDate livreAPartirDe, String capaUrl, boolean arCondicionado,
        String combustivel) {

    static AutomovelVitrineResponse de(Automovel a, Disponibilidade d, String capaUrl) {
        return new AutomovelVitrineResponse(a.getId(), a.getNumeroFrota(), NomeVeiculo.marca(a.getMarca()),
                NomeVeiculo.modelo(a.getModelo()), a.getAno(), a.getCor(), a.getCategoria(), a.getCambio(),
                a.getLugares(), a.getMalas(), a.getValorDiaria(), d.quantidadeDiarias(), d.valorTotal(),
                d.descontoPct(), d.valorDesconto(), d.faixaDescontoDias(), d.livre(), d.livreAPartirDe(), capaUrl,
                a.isArCondicionado(), a.getCombustivel());
    }
}

package br.pucminas.aluguelcarros.vitrine;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;

/**
 * Carro na lista da vitrine. Sem datas, quantidadeDiarias, valorTotal e livre vêm nulos.
 * livreAPartirDe só vem quando o carro está ocupado e tem previsão de volta.
 */
public record AutomovelVitrineResponse(Long id, Integer numeroFrota, String marca, String modelo, Integer ano,
        String cor, Categoria categoria, Cambio cambio, Integer lugares, Integer malas, BigDecimal valorDiaria,
        Integer quantidadeDiarias, BigDecimal valorTotal, Boolean livre, LocalDate livreAPartirDe) {

    static AutomovelVitrineResponse de(Automovel a, Disponibilidade d) {
        return new AutomovelVitrineResponse(a.getId(), a.getNumeroFrota(), a.getMarca(), a.getModelo(), a.getAno(),
                a.getCor(), a.getCategoria(), a.getCambio(), a.getLugares(), a.getMalas(), a.getValorDiaria(),
                d.quantidadeDiarias(), d.valorTotal(), d.livre(), d.livreAPartirDe());
    }
}

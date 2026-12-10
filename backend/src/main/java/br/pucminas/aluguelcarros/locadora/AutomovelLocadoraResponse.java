package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;
import java.util.List;

import br.pucminas.aluguelcarros.midia.FotoResponse;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.DocumentoExigido;

/**
 * Carro como a equipe enxerga: com placa, o estado do anúncio (ativo), as fotos na ordem da galeria (a primeira é a
 * capa) e os avisos do carro: lembretes de manutenção vencendo (a mesma regra do resumo do dia; carro desativado
 * fica com zero) e multas pendentes.
 */
public record AutomovelLocadoraResponse(Long id, Integer numeroFrota, String marca, String modelo, Integer ano,
        String cor, String placa, Categoria categoria, Cambio cambio, Integer lugares, Integer malas,
        BigDecimal valorDiaria, boolean ativo, List<DocumentoExigido> documentosExigidos,
        String observacaoDocumentos, String codigoFipe, String combustivel, BigDecimal caucao,
        List<String> itensIncluidos, boolean arCondicionado, boolean aprovacaoPropria, List<FotoResponse> fotos,
        long lembretesVencendo, long multasPendentes) {

    static AutomovelLocadoraResponse de(Automovel a, List<FotoResponse> fotos, long lembretesVencendo,
            long multasPendentes) {
        return new AutomovelLocadoraResponse(a.getId(), a.getNumeroFrota(), a.getMarca(), a.getModelo(), a.getAno(),
                a.getCor(), a.getPlaca(), a.getCategoria(), a.getCambio(), a.getLugares(), a.getMalas(),
                a.getValorDiaria(), a.isAtivo(), a.getDocumentosExigidos().stream().sorted().toList(),
                a.getObservacaoDocumentos(), a.getCodigoFipe(), a.getCombustivel(),
                a.getCaucao(), List.copyOf(a.getItensIncluidos()), a.isArCondicionado(), a.isAprovacaoPropria(), fotos,
                lembretesVencendo, multasPendentes);
    }
}

package br.pucminas.aluguelcarros.regras;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.RegraCombustivel;

/**
 * As regras claras do aluguel (da locadora ou o retrato gravado no pedido) e as frases que o cliente lê.
 * As frases são as mesmas de frasesDasRegras, no front (utils/regras.js). Combustível nulo quer dizer
 * "sem regra"; com km livre, limite e valor ficam nulos.
 */
public record RegrasDoAluguel(RegraCombustivel combustivel, boolean kmLivre, Integer kmLimiteDia,
        BigDecimal valorKmExcedente, BigDecimal franquiaSeguro, BigDecimal taxaAtrasoHora) {

    public static RegrasDoAluguel daLocadora(Locadora l) {
        return new RegrasDoAluguel(l.getRegraCombustivel(), l.isKmLivre(), l.getKmLimiteDia(),
                l.getValorKmExcedente(), l.getFranquiaSeguro(), l.getTaxaAtrasoHora());
    }

    /** As regras gravadas no pedido; pedido antigo (tudo nulo) fica sem regra e com km livre. */
    public static RegrasDoAluguel doPedido(PedidoAluguel p) {
        boolean livre = p.getKmLimiteDia() == null;
        return new RegrasDoAluguel(p.getRegraCombustivel(), livre, p.getKmLimiteDia(),
                livre ? null : p.getValorKmExcedente(), p.getFranquiaSeguro(), p.getTaxaAtrasoHora());
    }

    /** As frases da caixa "Regras do aluguel"; uma regra sem valor não aparece. */
    public List<String> frases() {
        List<String> lista = new ArrayList<>();
        for (String frase : new String[] {fraseCombustivel(), fraseKm(), fraseFranquia(), fraseAtraso()}) {
            if (frase != null) {
                lista.add(frase);
            }
        }
        return lista;
    }

    /** Os campos {regras.*} do contrato. No contrato, a regra sem valor vira uma frase que diz que não há regra. */
    public Map<String, String> camposDoContrato() {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("regras.combustivel", ouSenao(fraseCombustivel(), "Sem regra de combustível"));
        campos.put("regras.km", fraseKm());
        campos.put("regras.franquia", ouSenao(fraseFranquia(), "Sem franquia do seguro"));
        campos.put("regras.atraso", ouSenao(fraseAtraso(), "Sem taxa por hora de atraso"));
        return campos;
    }

    private String fraseCombustivel() {
        if (combustivel == null) {
            return null;
        }
        return switch (combustivel) {
            case MESMO_NIVEL -> "Devolva com o mesmo nível de combustível";
            case TANQUE_CHEIO -> "Devolva com o tanque cheio";
            case SEM_REGRA -> null;
        };
    }

    private String fraseKm() {
        if (kmLivre || kmLimiteDia == null || valorKmExcedente == null) {
            return "Quilometragem livre";
        }
        return "Até " + kmLimiteDia + " km por dia; acima disso, " + dinheiro(valorKmExcedente) + " por km";
    }

    private String fraseFranquia() {
        return franquiaSeguro == null ? null : "Franquia do seguro: " + dinheiro(franquiaSeguro);
    }

    private String fraseAtraso() {
        return taxaAtrasoHora == null ? null : "Atraso: " + dinheiro(taxaAtrasoHora) + " por hora";
    }

    private static String ouSenao(String valor, String padrao) {
        return valor == null ? padrao : valor;
    }

    // 2000 -> "R$ 2.000,00"
    private static String dinheiro(BigDecimal valor) {
        DecimalFormat f = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")));
        f.setRoundingMode(RoundingMode.HALF_UP);
        return "R$ " + f.format(valor);
    }
}

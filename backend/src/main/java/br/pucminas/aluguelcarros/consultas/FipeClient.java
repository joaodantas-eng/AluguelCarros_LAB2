package br.pucminas.aluguelcarros.consultas;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import br.pucminas.aluguelcarros.exception.ServicoExternoIndisponivelException;

/** Consulta a tabela FIPE (parallelum, API v2) para carros, com cache por caminho. */
@Component
public class FipeClient {

    private static final Logger log = LoggerFactory.getLogger(FipeClient.class);

    private final RestClient http;
    private final CacheExpiravel cache;

    public FipeClient(@Qualifier("fipe") RestClient http, CacheExpiravel cache) {
        this.http = http;
        this.cache = cache;
    }

    public List<OpcaoFipe> marcas() {
        return opcoes("/cars/brands");
    }

    public List<OpcaoFipe> modelos(String marca) {
        return opcoes("/cars/brands/{marca}/models", marca);
    }

    public List<OpcaoFipe> anos(String marca, String modelo) {
        return opcoes("/cars/brands/{marca}/models/{modelo}/years", marca, modelo);
    }

    public VeiculoFipe veiculo(String marca, String modelo, String ano) {
        String caminho = "/cars/brands/{marca}/models/{modelo}/years/{ano}";
        return cache.obter(chave(caminho, marca, modelo, ano), () -> {
            Map<String, Object> d = buscar(new ParameterizedTypeReference<Map<String, Object>>() { },
                    caminho, marca, modelo, ano);
            return new VeiculoFipe(texto(d.get("brand")), texto(d.get("model")), inteiro(d.get("modelYear")),
                    texto(d.get("fuel")), texto(d.get("codeFipe")), valor(texto(d.get("price"))),
                    texto(d.get("referenceMonth")));
        });
    }

    private List<OpcaoFipe> opcoes(String caminho, String... variaveis) {
        return cache.obter(chave(caminho, variaveis), () -> {
            List<Map<String, Object>> itens = buscar(new ParameterizedTypeReference<List<Map<String, Object>>>() { },
                    caminho, variaveis);
            return itens.stream().map(i -> new OpcaoFipe(texto(i.get("code")), texto(i.get("name")))).toList();
        });
    }

    private <T> T buscar(ParameterizedTypeReference<T> tipo, String caminho, String... variaveis) {
        try {
            T corpo = http.get().uri(caminho, (Object[]) variaveis).retrieve().body(tipo);
            if (corpo == null) {
                FalhaDeConsulta.registrar(log, "FIPE", "corpo vazio");
                throw new ServicoExternoIndisponivelException(null);
            }
            return corpo;
        } catch (RestClientResponseException e) {
            FalhaDeConsulta.registrar(log, "FIPE", e.getStatusCode().value());
            throw new ServicoExternoIndisponivelException(e);
        } catch (RestClientException e) {
            FalhaDeConsulta.registrar(log, "FIPE", e);
            throw new ServicoExternoIndisponivelException(e);
        }
    }

    // Chave do cache: o caminho com as variáveis no lugar
    private static String chave(String caminho, String... variaveis) {
        String resultado = caminho;
        for (String v : variaveis) {
            resultado = resultado.replaceFirst("\\{[a-z]+\\}", java.util.regex.Matcher.quoteReplacement(v));
        }
        return "fipe:" + resultado;
    }

    private static String texto(Object o) {
        return o == null ? null : o.toString();
    }

    private static Integer inteiro(Object o) {
        return o instanceof Number n ? Integer.valueOf(n.intValue()) : null;
    }

    /** "R$ 98.765,00" vira 98765.00 */
    static BigDecimal valor(String preco) {
        if (preco == null) {
            return null;
        }
        String limpo = preco.replace("R$", "").replace(".", "").replace(",", ".").trim();
        try {
            return new BigDecimal(limpo);
        } catch (NumberFormatException e) {
            throw new ServicoExternoIndisponivelException(e);
        }
    }
}

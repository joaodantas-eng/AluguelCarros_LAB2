package br.pucminas.aluguelcarros.consultas;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.exception.ServicoExternoIndisponivelException;

/** Consulta CEP e CNPJ na BrasilAPI, com cache por CEP/CNPJ. */
@Component
public class BrasilApiClient {

    private static final Logger log = LoggerFactory.getLogger(BrasilApiClient.class);

    private final RestClient http;
    private final CacheExpiravel cache;

    public BrasilApiClient(@Qualifier("brasilapi") RestClient http, CacheExpiravel cache) {
        this.http = http;
        this.cache = cache;
    }

    public EnderecoResponse cep(String informado) {
        String cep = somenteDigitos(informado);
        if (cep.length() != 8) {
            throw new RegraNegocioException("CEP inválido");
        }
        return cache.obter("cep:" + cep, () -> {
            Map<String, Object> d = buscar("CEP", "/cep/v2/{cep}", cep, "CEP não encontrado");
            return new EnderecoResponse(cep, texto(d.get("street")), texto(d.get("neighborhood")),
                    texto(d.get("city")), texto(d.get("state")));
        });
    }

    public EmpresaResponse cnpj(String informado) {
        String cnpj = somenteDigitos(informado);
        if (cnpj.length() != 14) {
            throw new RegraNegocioException("CNPJ inválido");
        }
        return cache.obter("cnpj:" + cnpj, () -> {
            Map<String, Object> d = buscar("CNPJ", "/cnpj/v1/{cnpj}", cnpj, "CNPJ não encontrado");
            return new EmpresaResponse(cnpj, texto(d.get("razao_social")), texto(d.get("nome_fantasia")),
                    endereco(d));
        });
    }

    // servico: "CEP" ou "CNPJ", só para o log (o valor consultado nunca vai para o log)
    private Map<String, Object> buscar(String servico, String caminho, String valor, String mensagemNaoEncontrado) {
        try {
            Map<String, Object> corpo = http.get().uri(caminho, valor).retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            if (corpo == null) {
                FalhaDeConsulta.registrar(log, servico, "corpo vazio");
                throw new ServicoExternoIndisponivelException(null);
            }
            return corpo;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                throw new NaoEncontradoException(mensagemNaoEncontrado);
            }
            FalhaDeConsulta.registrar(log, servico, e.getStatusCode().value());
            throw new ServicoExternoIndisponivelException(e);
        } catch (RestClientException e) {
            FalhaDeConsulta.registrar(log, servico, e);
            throw new ServicoExternoIndisponivelException(e);
        }
    }

    // "Rua A, 10 - Centro, Belo Horizonte/MG - CEP 30000000"
    private static String endereco(Map<String, Object> d) {
        String rua = juntar(", ", texto(d.get("logradouro")), texto(d.get("numero")));
        String cidade = juntar("/", texto(d.get("municipio")), texto(d.get("uf")));
        String bairroECidade = juntar(", ", texto(d.get("bairro")), cidade);
        String cep = texto(d.get("cep"));
        return juntar(" - ", rua, bairroECidade, cep == null || cep.isBlank() ? null : "CEP " + cep);
    }

    private static String juntar(String separador, String... partes) {
        return Stream.of(partes).filter(t -> t != null && !t.isBlank()).collect(Collectors.joining(separador));
    }

    private static String somenteDigitos(String texto) {
        return texto == null ? "" : texto.replaceAll("\\D", "");
    }

    private static String texto(Object o) {
        return o == null ? null : o.toString();
    }
}

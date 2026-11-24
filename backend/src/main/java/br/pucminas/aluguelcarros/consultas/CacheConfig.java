package br.pucminas.aluguelcarros.consultas;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Clientes HTTP (timeout de 5s) e cache de 24h das consultas externas. */
@Configuration
public class CacheConfig {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    @Bean
    CacheExpiravel cacheConsultas(Clock relogio) {
        return new CacheExpiravel(Duration.ofHours(24), relogio);
    }

    @Bean
    @Qualifier("fipe")
    RestClient fipeRestClient(@Value("${consultas.fipe.url:https://fipe.parallelum.com.br/api/v2}") String url,
            @Value("${FIPE_TOKEN:}") String token) {
        RestClient.Builder builder = RestClient.builder().baseUrl(url).requestFactory(fabrica());
        // O token só vai no cabeçalho quando existe; nunca é registrado em log
        if (token != null && !token.isBlank()) {
            builder.defaultHeader("X-Subscription-Token", token.trim());
        }
        return builder.build();
    }

    @Bean
    @Qualifier("brasilapi")
    RestClient brasilApiRestClient(@Value("${consultas.brasilapi.url:https://brasilapi.com.br/api}") String url) {
        return RestClient.builder().baseUrl(url).requestFactory(fabrica()).build();
    }

    private static JdkClientHttpRequestFactory fabrica() {
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
        fabrica.setReadTimeout(TIMEOUT);
        return fabrica;
    }
}

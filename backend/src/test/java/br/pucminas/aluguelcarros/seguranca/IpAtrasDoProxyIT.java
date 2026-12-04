package br.pucminas.aluguelcarros.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

/**
 * Com o servidor de verdade (Tomcat), atrás de um proxy local como o do Vite: o X-Forwarded-For de uma
 * conexão vinda de 127.0.0.1 vira o IP do limite de tentativas, então dois IPs de origem contam separado.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class IpAtrasDoProxyIT {

    @LocalServerPort int porta;
    @Autowired LimiteDeTentativas limite;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    @AfterEach
    void zerarTentativas() {
        limite.limpar();
    }

    @Test
    void xForwardedForDeProxyLocalContaComoIpsDiferentes() throws Exception {
        // 20 erros (em contas diferentes, numa locadora que não existe) vindos do IP 203.0.113.1 bloqueiam esse IP
        for (int i = 0; i < 20; i++) {
            assertThat(login(String.format("111111111%02d", i), "203.0.113.1")).isEqualTo(401);
        }
        assertThat(login("22222222222", "203.0.113.1")).isEqualTo(429);
        // A mesma conexão de 127.0.0.1, mas com outro X-Forwarded-For, é outro IP: não está bloqueado
        assertThat(login("33333333333", "203.0.113.2")).isEqualTo(401);
    }

    private int login(String cpf, String ipDeOrigem) throws Exception {
        HttpRequest requisicao = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + porta + "/api/l/sem-locadora/login"))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", ipDeOrigem)
                .POST(HttpRequest.BodyPublishers.ofString("{\"cpf\":\"" + cpf + "\",\"senha\":\"errada\"}"))
                .build();
        return http.send(requisicao, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}

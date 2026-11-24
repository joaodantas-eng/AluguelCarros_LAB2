package br.pucminas.aluguelcarros.seguranca;

import java.time.ZoneId;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Troca o relógio da aplicação pelo relógio ajustável dos testes. */
@TestConfiguration
public class RelogioDeTesteConfig {

    @Bean
    @Primary
    public RelogioDeTeste relogioDeTeste() {
        return new RelogioDeTeste(ZoneId.of("America/Sao_Paulo"));
    }
}

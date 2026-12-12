package br.pucminas.aluguelcarros.consultas;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class CacheExpiravelTest {

    @Test
    void passandoDoLimiteOsVencidosSaemNaProximaEscrita() {
        Instant[] agora = { Instant.parse("2026-12-10T10:00:00Z") };
        Clock relogio = new Clock() {
            @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return agora[0]; }
        };
        CacheExpiravel cache = new CacheExpiravel(Duration.ofHours(1), relogio);
        for (int i = 0; i <= CacheExpiravel.LIMITE_PARA_LIMPAR; i++) {
            cache.obter("a" + i, () -> "valor");
        }
        assertThat(cache.tamanho()).isEqualTo(CacheExpiravel.LIMITE_PARA_LIMPAR + 1);

        agora[0] = agora[0].plus(Duration.ofHours(2));
        cache.obter("nova", () -> "valor");
        assertThat(cache.tamanho()).isEqualTo(1);
    }

    @Test
    void abaixoDoLimiteNadaEhRemovido() {
        Clock relogio = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
        CacheExpiravel cache = new CacheExpiravel(Duration.ofHours(1), relogio);
        cache.obter("a", () -> "1");
        cache.obter("b", () -> "2");
        assertThat(cache.tamanho()).isEqualTo(2);
    }
}

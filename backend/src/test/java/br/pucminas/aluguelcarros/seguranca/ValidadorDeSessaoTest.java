package br.pucminas.aluguelcarros.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/** A comparação do iat (segundos) com a hora da troca de senha (com frações de segundo). */
class ValidadorDeSessaoTest {

    private static final LocalDateTime TROCA = LocalDateTime.of(2026, 12, 3, 10, 0, 0, 700_000_000);
    private static final Instant TROCA_SEM_FRACAO = TROCA.atZone(RelogioConfig.FUSO).toInstant().minusNanos(700_000_000);

    @Test
    void quemNuncaTrocouASenhaTemTokenValido() {
        assertThat(ValidadorDeSessao.emitidoDepoisDaTroca(TROCA_SEM_FRACAO.minusSeconds(3600), null)).isTrue();
    }

    @Test
    void tokenDoMesmoSegundoDaTrocaVale() {
        // O token novo, emitido na própria troca, tem iat truncado para o mesmo segundo
        assertThat(ValidadorDeSessao.emitidoDepoisDaTroca(TROCA_SEM_FRACAO, TROCA)).isTrue();
        assertThat(ValidadorDeSessao.emitidoDepoisDaTroca(TROCA_SEM_FRACAO.plusSeconds(1), TROCA)).isTrue();
    }

    @Test
    void tokenDoSegundoAnteriorNaoVale() {
        assertThat(ValidadorDeSessao.emitidoDepoisDaTroca(TROCA_SEM_FRACAO.minusSeconds(1), TROCA)).isFalse();
    }

    @Test
    void tokenSemIatNaoVale() {
        assertThat(ValidadorDeSessao.emitidoDepoisDaTroca(null, null)).isFalse();
    }
}

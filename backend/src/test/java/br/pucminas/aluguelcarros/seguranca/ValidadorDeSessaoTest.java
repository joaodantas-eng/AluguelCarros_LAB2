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

    @Test
    void cacheCheioLimpaOsVencidosAoLerUmaContaNova() {
        var usuarios = org.mockito.Mockito.mock(br.pucminas.aluguelcarros.repository.UsuarioRepository.class);
        org.mockito.Mockito.when(usuarios.senhaAlteradaEm(org.mockito.ArgumentMatchers.anyLong()))
                .thenReturn(java.util.Optional.of(new br.pucminas.aluguelcarros.repository.SenhaAlterada(null, true)));
        Instant[] agora = { Instant.parse("2026-12-10T10:00:00Z") };
        java.time.Clock relogio = new java.time.Clock() {
            @Override public java.time.ZoneId getZone() { return java.time.ZoneOffset.UTC; }
            @Override public java.time.Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return agora[0]; }
        };
        var validador = new ValidadorDeSessao(usuarios, relogio, 60);
        for (long id = 1; id <= ValidadorDeSessao.LIMITE_PARA_LIMPAR + 1; id++) {
            validador.validate(jwtDe(id));
        }
        assertThat(validador.tamanhoDoCache()).isEqualTo(ValidadorDeSessao.LIMITE_PARA_LIMPAR + 1);

        agora[0] = agora[0].plusSeconds(120);
        validador.validate(jwtDe(99999));
        assertThat(validador.tamanhoDoCache()).isEqualTo(1);
    }

    private static org.springframework.security.oauth2.jwt.Jwt jwtDe(long id) {
        return org.springframework.security.oauth2.jwt.Jwt.withTokenValue("t").header("alg", "none")
                .subject(String.valueOf(id)).issuedAt(Instant.parse("2026-12-10T09:00:00Z")).build();
    }
}

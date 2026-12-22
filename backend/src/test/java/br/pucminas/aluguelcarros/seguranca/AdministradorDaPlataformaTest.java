package br.pucminas.aluguelcarros.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AdministradorDaPlataformaTest {

    private static final Instant LIGOU = Instant.parse("2026-12-10T12:00:00.700Z");

    private static AdministradorDaPlataforma com(String email, String senha) {
        return new AdministradorDaPlataforma(email, senha, new BCryptPasswordEncoder(4), Clock.fixed(LIGOU, ZoneOffset.UTC));
    }

    @Test
    void semConfiguracaoNinguemEntra() {
        for (AdministradorDaPlataforma desligado : new AdministradorDaPlataforma[] { com("", ""),
                com("eu@site.test", ""), com("", "senha-bem-comprida") }) {
            assertThat(desligado.confere("", "")).isFalse();
            assertThat(desligado.confere("", "painel-desligado")).isFalse();
            assertThat(desligado.confere("eu@site.test", "painel-desligado")).isFalse();
            assertThat(desligado.confere("", "senha-bem-comprida")).isFalse();
            assertThat(desligado.aceitaTokenDe(LIGOU)).isFalse();
        }
    }

    @Test
    void confereEmailEmQualquerCaixaESenhaExata() {
        AdministradorDaPlataforma admin = com("Eu@Site.test", "senha-bem-comprida");
        assertThat(admin.confere(" eu@site.TEST ", "senha-bem-comprida")).isTrue();
        assertThat(admin.confere("eu@site.test", "Senha-bem-comprida")).isFalse();
        assertThat(admin.confere("outro@site.test", "senha-bem-comprida")).isFalse();
    }

    @Test
    void senhaCurtaNaoDeixaOServidorLigar() {
        assertThatThrownBy(() -> com("eu@site.test", "curta")).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_SENHA").hasMessageNotContaining("curta");
    }

    @Test
    void tokenDeAntesDeOServidorLigarNaoVale() {
        AdministradorDaPlataforma admin = com("eu@site.test", "senha-bem-comprida");
        assertThat(admin.aceitaTokenDe(LIGOU.minusSeconds(1))).isFalse();
        assertThat(admin.aceitaTokenDe(Instant.parse("2026-12-10T12:00:00Z"))).isTrue(); // mesmo segundo: o iat não tem fração
        assertThat(admin.aceitaTokenDe(null)).isFalse();
    }
}

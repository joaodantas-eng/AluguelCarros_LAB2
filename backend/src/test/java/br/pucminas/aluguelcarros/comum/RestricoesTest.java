package br.pucminas.aluguelcarros.comum;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class RestricoesTest {

    @Test
    void reconheceONomeDaRestricaoEmQualquerCamadaDaCausa() {
        var banco = new RuntimeException("Unique index or primary key violation: \"PUBLIC.UK_FUNCIONARIOS_EMAIL_INDEX_4\"");
        var erro = new DataIntegrityViolationException("could not execute statement", new RuntimeException("camada", banco));
        assertThat(Restricoes.violou(erro, "uk_funcionarios_email")).isTrue();
        assertThat(Restricoes.violou(erro, "UK_FUNCIONARIOS_EMAIL")).isTrue();
    }

    @Test
    void outraRestricaoNaoContaComoEssa() {
        var erro = new DataIntegrityViolationException("x", new RuntimeException("violates constraint \"uk_automoveis_locadora_placa\""));
        assertThat(Restricoes.violou(erro, "uk_funcionarios_email")).isFalse();
        assertThat(Restricoes.violou(new DataIntegrityViolationException("sem causa"), "uk_funcionarios_email")).isFalse();
    }
}

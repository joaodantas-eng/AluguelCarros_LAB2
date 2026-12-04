package br.pucminas.aluguelcarros.regras;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class SenhaProvisoriaTest {

    @Test
    void temOitoCaracteresDoAlfabetoSemLetrasParecidas() {
        for (int i = 0; i < 200; i++) {
            String senha = SenhaProvisoria.gerar();
            assertThat(senha).hasSize(8);
            assertThat(senha.chars().allMatch(c -> SenhaProvisoria.ALFABETO.indexOf(c) >= 0)).isTrue();
        }
        assertThat(SenhaProvisoria.ALFABETO).isEqualTo("ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789");
    }

    @Test
    void naoRepeteAsSenhas() {
        Set<String> senhas = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            senhas.add(SenhaProvisoria.gerar());
        }
        assertThat(senhas).hasSize(200);
    }
}

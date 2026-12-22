package br.pucminas.aluguelcarros.publicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BancoDaHospedagemTest {

    @Test
    void traduzOEnderecoDaHospedagem() {
        assertThat(BancoDaHospedagem.variaveis("postgres://dono:s%40+nha:1@db.interno:5432/loja?sslmode=require"))
                .containsEntry("SUPABASE_DB_URL", "jdbc:postgresql://db.interno:5432/loja?sslmode=require")
                .containsEntry("SUPABASE_DB_USER", "dono")
                .containsEntry("SUPABASE_DB_PASSWORD", "s@+nha:1");
        assertThat(BancoDaHospedagem.variaveis("postgresql://a:b@host/loja"))
                .containsEntry("SUPABASE_DB_URL", "jdbc:postgresql://host/loja");
    }

    @Test
    void semDatabaseUrlNaoMudaNada() {
        assertThat(BancoDaHospedagem.variaveis(null)).isEmpty();
        assertThat(BancoDaHospedagem.variaveis(" ")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = { "mysql://a:segredo@host/loja", "postgres://host/loja", "postgres://a:segredo com espaço@host/x" })
    void enderecoInvalidoNaoMostraASenhaNoErro(String url) {
        assertThatThrownBy(() -> BancoDaHospedagem.variaveis(url)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DATABASE_URL").hasMessageNotContaining("segredo").hasNoCause();
    }
}

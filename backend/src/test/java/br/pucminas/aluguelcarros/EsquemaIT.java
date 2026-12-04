package br.pucminas.aluguelcarros;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import br.pucminas.aluguelcarros.repository.LocadoraRepository;

@SpringBootTest
@ActiveProfiles("test")
class EsquemaIT {

    @Autowired
    LocadoraRepository repo;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void contextoSobeComFlywayEValidacao() {
        assertThat(repo.count()).isZero();
    }

    // A V8_1 (índice em lower(email) da equipe) é uma migração Java: o Flyway precisa encontrá-la.
    // No H2 ela não cria nada; no PostgreSQL cria o índice.
    @Test
    void migracaoJavaDoEmailDaEquipeRoda() {
        assertThat(jdbc.queryForObject(
                "select count(*) from \"flyway_schema_history\" where \"version\" = '8.1' and \"success\"", Integer.class))
            .isEqualTo(1);
    }
}

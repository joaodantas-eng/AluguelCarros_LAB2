package br.pucminas.aluguelcarros;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import br.pucminas.aluguelcarros.repository.LocadoraRepository;

@SpringBootTest
@ActiveProfiles("test")
class EsquemaIT {

    @Autowired
    LocadoraRepository repo;

    @Test
    void contextoSobeComFlywayEValidacao() {
        assertThat(repo.count()).isZero();
    }
}

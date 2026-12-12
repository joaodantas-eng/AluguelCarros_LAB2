package br.pucminas.aluguelcarros;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.TimeZone;

import org.junit.jupiter.api.Test;

/** O fuso do sistema não depende do fuso do servidor (um servidor em UTC deslocaria as datas em 3 horas). */
class FusoHorarioTest {

    @Test
    void mainFixaOFusoDeSaoPauloMesmoNumServidorEmUtc() {
        TimeZone antes = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            AluguelCarrosApplication.fixarFuso();
            assertThat(TimeZone.getDefault().getID()).isEqualTo("America/Sao_Paulo");
        } finally {
            TimeZone.setDefault(antes);
        }
    }

    @Test
    void testesRodamNoMesmoFusoDoSistema() {
        // O pom passa -Duser.timezone para os testes, que não passam pelo main
        assertThat(TimeZone.getDefault().getID()).isEqualTo(AluguelCarrosApplication.FUSO);
    }

    @Test
    void hibernateUsaOMesmoFusoDaJvm() throws IOException {
        Properties propriedades = new Properties();
        try (InputStream arquivo = getClass().getResourceAsStream("/application.properties")) {
            propriedades.load(new java.io.InputStreamReader(arquivo, java.nio.charset.StandardCharsets.UTF_8));
        }
        assertThat(propriedades.getProperty("spring.jpa.properties.hibernate.jdbc.time_zone"))
            .isEqualTo(AluguelCarrosApplication.FUSO);
    }
}

package br.pucminas.aluguelcarros;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.scheduling.annotation.EnableScheduling;

import br.pucminas.aluguelcarros.publicacao.BancoDaHospedagem;
import br.pucminas.aluguelcarros.seguranca.RelogioConfig;

// Classe principal: é por aqui que o Spring Boot inicia o sistema
@SpringBootApplication
// Páginas saem como { content, page: { size, number, totalElements, totalPages } }, formato estável
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
// Rotinas agendadas: limpeza diária dos contratos com a guarda de 5 anos vencida
@EnableScheduling
public class AluguelCarrosApplication {

    /** Fuso de todas as datas: o do relógio (RelogioConfig), igual ao hibernate.jdbc.time_zone do properties. */
    public static final String FUSO = RelogioConfig.FUSO.getId();

    public static void main(String[] args) {
        fixarFuso();
        SpringApplication aplicacao = new SpringApplication(AluguelCarrosApplication.class);
        aplicacao.setDefaultProperties(BancoDaHospedagem.variaveis(System.getenv("DATABASE_URL")));
        aplicacao.run(args);
    }

    /**
     * O LocalDateTime vira Timestamp no fuso padrão da JVM, e o hibernate.jdbc.time_zone converte desse fuso
     * para o do banco. Num servidor em UTC, sem isto, toda data gravada ou lida andaria 3 horas. Fixar o fuso
     * da JVM antes do Spring deixa o sistema igual em qualquer servidor. Os testes não passam por aqui: o pom
     * passa o mesmo fuso com -Duser.timezone.
     */
    static void fixarFuso() {
        TimeZone.setDefault(TimeZone.getTimeZone(FUSO));
    }
}

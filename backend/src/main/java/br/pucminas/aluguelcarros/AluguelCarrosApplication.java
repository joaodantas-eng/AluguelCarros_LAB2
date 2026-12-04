package br.pucminas.aluguelcarros;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.scheduling.annotation.EnableScheduling;

// Classe principal: é por aqui que o Spring Boot inicia o sistema
@SpringBootApplication
// Páginas saem como { content, page: { size, number, totalElements, totalPages } }, formato estável
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
// Rotinas agendadas: limpeza diária dos contratos com a guarda de 5 anos vencida
@EnableScheduling
public class AluguelCarrosApplication {

    public static void main(String[] args) {
        SpringApplication.run(AluguelCarrosApplication.class, args);
    }
}

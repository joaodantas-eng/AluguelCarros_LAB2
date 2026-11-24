package br.pucminas.aluguelcarros;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

// Classe principal: é por aqui que o Spring Boot inicia o sistema
@SpringBootApplication
// Páginas saem como { content, page: { size, number, totalElements, totalPages } }, formato estável
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class AluguelCarrosApplication {

    public static void main(String[] args) {
        SpringApplication.run(AluguelCarrosApplication.class, args);
    }
}

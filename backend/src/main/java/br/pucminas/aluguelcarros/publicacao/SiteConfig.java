package br.pucminas.aluguelcarros.publicacao;

import java.io.IOException;
import java.time.Duration;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * No site publicado, este servidor entrega também as telas (a pasta dist do front, que o Dockerfile copia para
 * classpath:/static/). Assim site e API ficam no mesmo endereço, sem CORS. No desenvolvimento a pasta não existe:
 * quem entrega as telas é o Vite.
 */
@Configuration
public class SiteConfig implements WebMvcConfigurer {

    private static final String PASTA = "classpath:/static/";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        // O nome desses arquivos muda quando o conteúdo muda: o navegador pode guardar por um ano
        registro.addResourceHandler("/assets/**")
                .addResourceLocations(PASTA + "assets/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
        // O resto (index.html, sw.js, ícone) é conferido a cada visita: a versão nova aparece logo
        registro.addResourceHandler("/**")
                .addResourceLocations(PASTA)
                .setCacheControl(CacheControl.noCache())
                // O pacote grava todos os arquivos com a mesma data (1980): comparada, ela diria "não mudou" para sempre
                .setUseLastModified(false)
                .resourceChain(true)
                .addResolver(new TelaOuArquivo());
    }

    /** /l/estrela/carros é uma tela do React, não um arquivo: recebe o index.html, e o roteador do front abre a tela. */
    private static final class TelaOuArquivo extends PathResourceResolver {

        @Override
        protected Resource getResource(String caminho, Resource pasta) throws IOException {
            Resource arquivo = super.getResource(caminho, pasta);
            if (arquivo != null) {
                return arquivo;
            }
            boolean api = caminho.equals("api") || caminho.startsWith("api/");
            // Nome com ponto é arquivo que não existe (foto.png): 404, e não uma tela
            return api || caminho.contains(".") ? null : super.getResource("index.html", pasta);
        }
    }
}

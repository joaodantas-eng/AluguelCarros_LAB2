package br.pucminas.aluguelcarros.seguranca;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;

import jakarta.servlet.http.HttpServletResponse;

/** Escreve { "mensagem": "..." } nas respostas de erro da camada de segurança (fora dos controllers). */
final class RespostaDeErro {

    static final String NAO_AUTENTICADO = "Sessão inválida ou expirada. Entre novamente.";
    static final String SEM_PERMISSAO = "Você não tem permissão para esta ação";

    private RespostaDeErro() {
    }

    static void escrever(HttpServletResponse resposta, int status, String mensagem) throws IOException {
        resposta.setStatus(status);
        resposta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String texto = mensagem.replace("\\", "\\\\").replace("\"", "\\\"");
        resposta.getWriter().write("{\"mensagem\":\"" + texto + "\"}");
    }
}

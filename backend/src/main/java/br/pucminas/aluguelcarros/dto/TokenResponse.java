package br.pucminas.aluguelcarros.dto;

/** Resposta do login: o token JWT e os dados que o front mostra e usa para voltar ao login certo. */
public record TokenResponse(String token, String nome, String perfil, String slug) {
}

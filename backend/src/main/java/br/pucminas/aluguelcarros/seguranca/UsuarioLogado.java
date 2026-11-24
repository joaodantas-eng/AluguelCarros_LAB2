package br.pucminas.aluguelcarros.seguranca;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Quem está logado, lido do token JWT.
 * Os controllers recebem {@code @AuthenticationPrincipal Jwt jwt} e chamam {@code UsuarioLogado.de(jwt)}.
 */
public record UsuarioLogado(Long usuarioId, Long locadoraId, String perfil, String slug) {

    public static final String CLIENTE = "CLIENTE";
    public static final String DONO = "DONO";
    public static final String ATENDENTE = "ATENDENTE";

    public static UsuarioLogado de(Jwt jwt) {
        Number locadoraId = jwt.getClaim(TokenService.CLAIM_LOCADORA);
        return new UsuarioLogado(
                Long.valueOf(jwt.getSubject()),
                locadoraId.longValue(),
                jwt.getClaimAsString(TokenService.CLAIM_PERFIL),
                jwt.getClaimAsString(TokenService.CLAIM_SLUG));
    }
}

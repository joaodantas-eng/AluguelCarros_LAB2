package br.pucminas.aluguelcarros.seguranca;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Token do administrador da plataforma: vale só se foi emitido depois que este servidor ligou e se o painel está
 * configurado. Os tokens dos outros perfis passam daqui para o ValidadorDeSessao.
 */
class ValidadorDoAdministrador implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error SESSAO_ENCERRADA = new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN,
            "Sessão inválida ou encerrada", null);

    private final AdministradorDaPlataforma administrador;
    private final ValidadorDeSessao outrosPerfis;

    ValidadorDoAdministrador(AdministradorDaPlataforma administrador, ValidadorDeSessao outrosPerfis) {
        this.administrador = administrador;
        this.outrosPerfis = outrosPerfis;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        if (!UsuarioLogado.ehAdministrador(jwt)) {
            return outrosPerfis.validate(jwt);
        }
        return administrador.aceitaTokenDe(jwt.getIssuedAt()) ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(SESSAO_ENCERRADA);
    }
}

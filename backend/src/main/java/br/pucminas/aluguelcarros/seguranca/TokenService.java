package br.pucminas.aluguelcarros.seguranca;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import br.pucminas.aluguelcarros.model.Usuario;

/** Gera o token JWT (HMAC SHA-256) entregue no login. Vale 12 horas e não tem refresh. */
@Service
public class TokenService {

    public static final Duration VALIDADE = Duration.ofHours(12);

    static final String CLAIM_LOCADORA = "locadoraId";
    static final String CLAIM_PERFIL = "perfil";
    static final String CLAIM_SLUG = "slug";
    static final String CLAIM_NOME = "nome";

    private final JwtEncoder encoder;
    private final Clock relogio;

    public TokenService(JwtEncoder encoder, Clock relogio) {
        this.encoder = encoder;
        this.relogio = relogio;
    }

    public String gerar(Usuario usuario) {
        Instant agora = relogio.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(usuario.getId()))
                .issuedAt(agora)
                .expiresAt(agora.plus(VALIDADE))
                .claim(CLAIM_LOCADORA, usuario.getLocadora().getId())
                .claim(CLAIM_PERFIL, usuario.getPerfil())
                .claim(CLAIM_SLUG, usuario.getLocadora().getSlug())
                .claim(CLAIM_NOME, usuario.getNome())
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        return encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
    }
}

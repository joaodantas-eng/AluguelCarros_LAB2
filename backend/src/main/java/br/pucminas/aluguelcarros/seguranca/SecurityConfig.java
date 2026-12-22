package br.pucminas.aluguelcarros.seguranca;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtTypeValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Segurança com token JWT (OAuth2 Resource Server do Spring, chave HMAC SHA-256 do JWT_SECRET).
 * Sem sessão: cada requisição logada manda "Authorization: Bearer ...".
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    // Tudo que não é /api são as telas e os arquivos do site (SiteConfig): públicos e só para ler
    private static final RequestMatcher TELAS_DO_SITE = new AndRequestMatcher(
            new OrRequestMatcher(PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/**"),
                    PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.HEAD, "/**")),
            new NegatedRequestMatcher(PathPatternRequestMatcher.withDefaults().matcher("/api/**")));

    // O navegador só aceita código, letras e imagens deste site. blob: e data: são as fotos protegidas por login, a
    // prévia antes do envio e o QR code. O estilo inline é o style={{...}} de algumas telas
    private static final String POLITICA_DE_CONTEUDO = "default-src 'self'; script-src 'self'; "
            + "style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; font-src 'self' data:; "
            + "object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, FiltroLocadoraAtiva filtroLocadoraAtiva) throws Exception {
        AuthenticationEntryPoint naoAutenticado = (requisicao, resposta, erro) ->
                RespostaDeErro.escrever(resposta, HttpServletResponse.SC_UNAUTHORIZED, RespostaDeErro.NAO_AUTENTICADO);
        AccessDeniedHandler semPermissao = (requisicao, resposta, erro) ->
                RespostaDeErro.escrever(resposta, HttpServletResponse.SC_FORBIDDEN, RespostaDeErro.SEM_PERMISSAO);

        http
            .csrf(csrf -> csrf.disable())
            .headers(cabecalhos -> cabecalhos
                .contentSecurityPolicy(politica -> politica.policyDirectives(POLITICA_DE_CONTEUDO))
                .referrerPolicy(referencia -> referencia
                    .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)))
            .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(regras -> regras
                .requestMatchers("/error").permitAll()
                .requestMatchers(TELAS_DO_SITE).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/saude").permitAll()
                .requestMatchers("/api/l/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/app/equipe.webmanifest", "/api/app/icone-*.png").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/equipe/login", "/api/plataforma/login").permitAll()
                .requestMatchers("/api/plataforma/**").hasRole(UsuarioLogado.ADMIN)
                .requestMatchers("/api/cliente/**").hasRole(UsuarioLogado.CLIENTE)
                .requestMatchers("/api/locadora/**").hasAnyRole(UsuarioLogado.DONO, UsuarioLogado.ATENDENTE)
                .anyRequest().authenticated())
            .oauth2ResourceServer(recurso -> recurso
                .bearerTokenResolver(tokenSoEmRotaLogada())
                .jwt(jwt -> jwt.jwtAuthenticationConverter(conversorDePerfil()))
                .authenticationEntryPoint(naoAutenticado)
                .accessDeniedHandler(semPermissao))
            .exceptionHandling(erros -> erros
                .authenticationEntryPoint(naoAutenticado)
                .accessDeniedHandler(semPermissao))
            .addFilterAfter(filtroLocadoraAtiva, BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    // Nas rotas públicas o cabeçalho Authorization é ignorado: um token vencido guardado no
    // front não pode impedir o login nem a vitrine (e o FiltroLocadoraAtiva nem chega a vê-lo)
    private static BearerTokenResolver tokenSoEmRotaLogada() {
        RequestMatcher rotasPublicas = new OrRequestMatcher(
                PathPatternRequestMatcher.withDefaults().matcher("/api/l/**"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/app/equipe.webmanifest"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/app/icone-*.png"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/equipe/login"),
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/plataforma/login"));
        DefaultBearerTokenResolver padrao = new DefaultBearerTokenResolver();
        return requisicao -> rotasPublicas.matches(requisicao) ? null : padrao.resolve(requisicao);
    }

    // O claim "perfil" vira a autoridade ROLE_CLIENTE, ROLE_DONO, ROLE_ATENDENTE ou ROLE_ADMIN
    private static JwtAuthenticationConverter conversorDePerfil() {
        JwtGrantedAuthoritiesConverter autoridades = new JwtGrantedAuthoritiesConverter();
        autoridades.setAuthoritiesClaimName(TokenService.CLAIM_PERFIL);
        autoridades.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(autoridades);
        return conversor;
    }

    // Não é @Component para não ser registrado duas vezes (fora e dentro da cadeia de segurança)
    @Bean
    public FiltroLocadoraAtiva filtroLocadoraAtiva(LocadoraRepository locadoras, Clock relogio,
            @Value("${aluguelcarros.seguranca.cache-locadora-ativa-segundos:60}") long segundosDeCache) {
        return new FiltroLocadoraAtiva(locadoras, relogio, Duration.ofSeconds(segundosDeCache));
    }

    @Bean
    public SecretKey chaveJwt(@Value("${aluguelcarros.jwt.segredo}") String segredo) {
        byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET precisa ter pelo menos 32 bytes");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey chaveJwt) {
        return NimbusJwtEncoder.withSecretKey(chaveJwt).algorithm(MacAlgorithm.HS256).build();
    }

    // A validade (exp) é conferida pelo mesmo relógio que gera o token; depois, se a senha não foi
    // trocada depois da emissão (ValidadorDeSessao; o administrador da plataforma tem regra própria)
    @Bean
    public JwtDecoder jwtDecoder(SecretKey chaveJwt, Clock relogio, ValidadorDeSessao validadorDeSessao,
            AdministradorDaPlataforma administrador) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(chaveJwt).macAlgorithm(MacAlgorithm.HS256).build();
        JwtTimestampValidator validade = new JwtTimestampValidator(Duration.ZERO);
        validade.setClock(relogio);
        validade.setAllowEmptyExpiryClaim(false);
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(validade, JwtTypeValidator.jwt(),
                        new ValidadorDoAdministrador(administrador, validadorDeSessao)));
        return decoder;
    }

    // As senhas são guardadas criptografadas com BCrypt
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

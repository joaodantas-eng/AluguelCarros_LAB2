package br.pucminas.aluguelcarros.plataforma;

import java.util.Locale;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.dto.LoginEquipeRequest;
import br.pucminas.aluguelcarros.exception.CredenciaisInvalidasException;
import br.pucminas.aluguelcarros.seguranca.AdministradorDaPlataforma;
import br.pucminas.aluguelcarros.seguranca.LimiteDeTentativas;
import br.pucminas.aluguelcarros.seguranca.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/** Login do administrador da plataforma, com o mesmo limite de tentativas dos outros logins. */
@RestController
public class LoginPlataformaController {

    public record TokenPlataformaResponse(String token) {
    }

    private final AdministradorDaPlataforma administrador;
    private final TokenService tokens;
    private final LimiteDeTentativas limite;

    public LoginPlataformaController(AdministradorDaPlataforma administrador, TokenService tokens,
            LimiteDeTentativas limite) {
        this.administrador = administrador;
        this.tokens = tokens;
        this.limite = limite;
    }

    @PostMapping("/api/plataforma/login")
    public TokenPlataformaResponse entrar(@Valid @RequestBody LoginEquipeRequest dados, HttpServletRequest requisicao) {
        String conta = LimiteDeTentativas.contaDaPlataforma(dados.email().trim().toLowerCase(Locale.ROOT));
        String ip = requisicao.getRemoteAddr();
        limite.reservar(conta, ip);
        if (!administrador.confere(dados.email(), dados.senha())) {
            throw new CredenciaisInvalidasException("E-mail ou senha inválidos");
        }
        limite.registrarSucesso(conta, ip);
        return new TokenPlataformaResponse(tokens.gerarDoAdministrador());
    }
}

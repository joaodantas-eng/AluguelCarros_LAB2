package br.pucminas.aluguelcarros.locadora;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/** Minha conta da equipe: dono e atendente (a SecurityConfig já limita /api/locadora/** à equipe). */
@RestController
@RequestMapping("/api/locadora/conta")
public class ContaController {

    private final ContaService service;

    public ContaController(ContaService service) {
        this.service = service;
    }

    @GetMapping
    public ContaResponse ver(@AuthenticationPrincipal Jwt jwt) {
        return service.ver(UsuarioLogado.de(jwt));
    }

    @PutMapping("/senha")
    public NovoTokenResponse trocarSenha(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TrocaSenhaRequest dados,
            HttpServletRequest requisicao) {
        return service.trocarSenha(UsuarioLogado.de(jwt), dados, requisicao.getRemoteAddr());
    }
}

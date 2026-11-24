package br.pucminas.aluguelcarros.cliente;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Perfil do cliente logado (perfil CLIENTE). */
@RestController
@RequestMapping("/api/cliente/perfil")
public class PerfilClienteController {

    private final PerfilClienteService service;

    public PerfilClienteController(PerfilClienteService service) {
        this.service = service;
    }

    @GetMapping
    public PerfilResponse ver(@AuthenticationPrincipal Jwt jwt) {
        return service.ver(UsuarioLogado.de(jwt));
    }

    @PutMapping
    public PerfilResponse alterar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PerfilRequest dados) {
        return service.alterar(UsuarioLogado.de(jwt), dados);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@AuthenticationPrincipal Jwt jwt) {
        service.excluir(UsuarioLogado.de(jwt));
    }
}

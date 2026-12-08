package br.pucminas.aluguelcarros.locadora;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Adicionais do pedido (cadeirinha, motorista extra...): só o dono, sempre da locadora do token. */
@RestController
@RequestMapping("/api/locadora/adicionais")
@PreAuthorize("hasRole('DONO')")
public class AdicionalController {

    private final AdicionalService service;

    public AdicionalController(AdicionalService service) {
        this.service = service;
    }

    @GetMapping
    public List<AdicionalResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return service.listar(UsuarioLogado.de(jwt).locadoraId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdicionalResponse criar(@AuthenticationPrincipal Jwt jwt, @RequestBody AdicionalRequest dados) {
        return service.criar(UsuarioLogado.de(jwt).locadoraId(), dados);
    }

    @PutMapping("/{id}")
    public AdicionalResponse alterar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestBody AdicionalRequest dados) {
        return service.alterar(UsuarioLogado.de(jwt).locadoraId(), id, dados);
    }
}

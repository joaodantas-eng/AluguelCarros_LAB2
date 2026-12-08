package br.pucminas.aluguelcarros.locadora;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Primeiros passos da locadora nova: só o dono, sempre da locadora do token. */
@RestController
@RequestMapping("/api/locadora/primeiros-passos")
public class PrimeirosPassosController {

    private final PrimeirosPassosService service;

    public PrimeirosPassosController(PrimeirosPassosService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasRole('DONO')")
    public PrimeirosPassosResponse buscar(@AuthenticationPrincipal Jwt jwt) {
        return service.buscar(UsuarioLogado.de(jwt).locadoraId());
    }

    @PutMapping("/oculto")
    @PreAuthorize("hasRole('DONO')")
    public ResponseEntity<Void> ocultar(@AuthenticationPrincipal Jwt jwt) {
        service.ocultar(UsuarioLogado.de(jwt).locadoraId());
        return ResponseEntity.noContent().build();
    }
}

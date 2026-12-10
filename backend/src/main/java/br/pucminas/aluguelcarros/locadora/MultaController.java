package br.pucminas.aluguelcarros.locadora;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Multas do carro (dono e atendente). Sempre filtrado pela locadora do token. */
@RestController
@RequestMapping("/api/locadora/automoveis/{automovelId}/multas")
public class MultaController {

    private final MultaService service;

    public MultaController(MultaService service) {
        this.service = service;
    }

    @GetMapping
    public List<MultaResponse> listar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long automovelId) {
        return service.listar(UsuarioLogado.de(jwt), automovelId);
    }

    @PostMapping
    public ResponseEntity<MultaResponse> criar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long automovelId,
            @Valid @RequestBody MultaRequest dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(UsuarioLogado.de(jwt), automovelId, dados));
    }

    @PatchMapping("/{multaId}")
    public MultaResponse mudarSituacao(@AuthenticationPrincipal Jwt jwt, @PathVariable Long automovelId,
            @PathVariable Long multaId, @Valid @RequestBody SituacaoMultaRequest dados) {
        return service.mudarSituacao(UsuarioLogado.de(jwt), automovelId, multaId, dados.situacao());
    }
}

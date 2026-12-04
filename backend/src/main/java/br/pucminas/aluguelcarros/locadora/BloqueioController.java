package br.pucminas.aluguelcarros.locadora;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Bloqueio do carro por datas (dono e atendente). Sempre filtrado pela locadora do token. */
@RestController
@RequestMapping("/api/locadora/automoveis/{automovelId}/bloqueios")
public class BloqueioController {

    private final BloqueioService service;

    public BloqueioController(BloqueioService service) {
        this.service = service;
    }

    @GetMapping
    public List<BloqueioResponse> listar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long automovelId) {
        return service.listar(UsuarioLogado.de(jwt), automovelId);
    }

    @PostMapping
    public ResponseEntity<BloqueioResponse> criar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long automovelId,
            @Valid @RequestBody BloqueioRequest dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(UsuarioLogado.de(jwt), automovelId, dados));
    }

    @DeleteMapping("/{bloqueioId}")
    public ResponseEntity<Void> remover(@AuthenticationPrincipal Jwt jwt, @PathVariable Long automovelId,
            @PathVariable Long bloqueioId) {
        service.remover(UsuarioLogado.de(jwt), automovelId, bloqueioId);
        return ResponseEntity.noContent().build();
    }
}

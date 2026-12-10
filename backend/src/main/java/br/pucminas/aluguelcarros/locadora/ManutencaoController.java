package br.pucminas.aluguelcarros.locadora;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Lembretes de manutenção do carro (dono e atendente). Sempre filtrado pela locadora do token. */
@RestController
@RequestMapping("/api/locadora/automoveis/{automovelId}/manutencao")
public class ManutencaoController {

    private final ManutencaoService service;

    public ManutencaoController(ManutencaoService service) {
        this.service = service;
    }

    @GetMapping
    public ManutencaoResponse listar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long automovelId) {
        return service.listar(UsuarioLogado.de(jwt), automovelId);
    }

    @PostMapping
    public ResponseEntity<LembreteResponse> criar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long automovelId,
            @Valid @RequestBody LembreteRequest dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(UsuarioLogado.de(jwt), automovelId, dados));
    }

    @PatchMapping("/{lembreteId}/concluir")
    public LembreteResponse concluir(@AuthenticationPrincipal Jwt jwt, @PathVariable Long automovelId,
            @PathVariable Long lembreteId) {
        return service.concluir(UsuarioLogado.de(jwt), automovelId, lembreteId);
    }

    @DeleteMapping("/{lembreteId}")
    public ResponseEntity<Void> remover(@AuthenticationPrincipal Jwt jwt, @PathVariable Long automovelId,
            @PathVariable Long lembreteId) {
        service.remover(UsuarioLogado.de(jwt), automovelId, lembreteId);
        return ResponseEntity.noContent().build();
    }
}

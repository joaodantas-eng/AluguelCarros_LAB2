package br.pucminas.aluguelcarros.locadora;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Tela Equipe: só o dono vê e mexe na equipe da própria locadora (inclusive a senha provisória do atendente). */
@RestController
@RequestMapping("/api/locadora/equipe")
@PreAuthorize("hasRole('DONO')")
public class EquipeController {

    private final EquipeService service;

    public EquipeController(EquipeService service) {
        this.service = service;
    }

    @GetMapping
    public List<MembroEquipeResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return service.listar(UsuarioLogado.de(jwt).locadoraId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MembroEquipeResponse cadastrar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NovoAtendenteRequest dados) {
        return service.cadastrar(UsuarioLogado.de(jwt).locadoraId(), dados);
    }

    // A senha sai só nesta resposta (o dono passa para o atendente)
    @PostMapping("/{id}/senha-provisoria")
    public SenhaProvisoriaResponse gerarSenhaProvisoria(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.gerarSenhaProvisoria(UsuarioLogado.de(jwt).locadoraId(), id);
    }

    @PatchMapping("/{id}/ativo")
    public MembroEquipeResponse mudarAtivo(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody AtivoRequest dados) {
        return service.mudarAtivo(UsuarioLogado.de(jwt).locadoraId(), id, dados.ativo());
    }
}

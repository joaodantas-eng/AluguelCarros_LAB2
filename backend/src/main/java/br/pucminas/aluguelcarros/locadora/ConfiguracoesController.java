package br.pucminas.aluguelcarros.locadora;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Configurações da locadora: a equipe lê, só o dono altera. */
@RestController
@RequestMapping("/api/locadora/configuracoes")
public class ConfiguracoesController {

    private final ConfiguracoesService service;

    public ConfiguracoesController(ConfiguracoesService service) {
        this.service = service;
    }

    @GetMapping
    public ConfiguracoesResponse buscar(@AuthenticationPrincipal Jwt jwt) {
        return service.buscar(UsuarioLogado.de(jwt).locadoraId());
    }

    @GetMapping("/cores")
    public List<CorResponse> cores() {
        return service.cores();
    }

    @GetMapping("/contrato/padrao")
    public ContratoPadraoResponse contratoPadrao() {
        return service.contratoPadrao();
    }

    @PutMapping
    @PreAuthorize("hasRole('DONO')")
    public ConfiguracoesResponse atualizar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ConfiguracoesRequest dados) {
        return service.atualizar(UsuarioLogado.de(jwt).locadoraId(), dados);
    }
}

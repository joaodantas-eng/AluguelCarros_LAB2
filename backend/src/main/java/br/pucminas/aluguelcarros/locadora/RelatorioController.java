package br.pucminas.aluguelcarros.locadora;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Relatório do mês: só o dono, sempre da locadora do token. */
@RestController
@RequestMapping("/api/locadora/relatorio")
public class RelatorioController {

    private final RelatorioService service;

    public RelatorioController(RelatorioService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasRole('DONO')")
    public RelatorioResponse relatorio(@AuthenticationPrincipal Jwt jwt, @RequestParam int ano, @RequestParam int mes) {
        return service.relatorio(UsuarioLogado.de(jwt).locadoraId(), ano, mes);
    }
}

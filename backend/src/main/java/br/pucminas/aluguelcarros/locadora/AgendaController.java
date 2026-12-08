package br.pucminas.aluguelcarros.locadora;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Agenda da frota: dono e atendente, sempre da locadora do token. Sem início, começa hoje. */
@RestController
@RequestMapping("/api/locadora/agenda")
public class AgendaController {

    private final AgendaService service;

    public AgendaController(AgendaService service) {
        this.service = service;
    }

    @GetMapping
    public AgendaResponse agenda(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(defaultValue = "14") int dias) {
        return service.agenda(UsuarioLogado.de(jwt).locadoraId(), inicio, dias);
    }
}

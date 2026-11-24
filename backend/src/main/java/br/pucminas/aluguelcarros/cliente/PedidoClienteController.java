package br.pucminas.aluguelcarros.cliente;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.dto.PedidoResponse;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Pedidos do cliente logado (perfil CLIENTE). */
@RestController
@RequestMapping("/api/cliente/pedidos")
public class PedidoClienteController {

    private final PedidoClienteService service;

    public PedidoClienteController(PedidoClienteService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PedidoResponse criar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PedidoRequest dados) {
        return service.criar(UsuarioLogado.de(jwt), dados);
    }

    @GetMapping
    public List<PedidoResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return service.listar(UsuarioLogado.de(jwt));
    }

    @PutMapping("/{id}")
    public PedidoResponse alterar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody PedidoRequest dados) {
        return service.alterar(UsuarioLogado.de(jwt), id, dados);
    }

    @PatchMapping("/{id}/cancelar")
    public PedidoResponse cancelar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.cancelar(UsuarioLogado.de(jwt), id);
    }
}

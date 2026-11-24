package br.pucminas.aluguelcarros.locadora;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.dto.PedidoResponse;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Pedidos da locadora (dono e atendente): listar, avaliar, retirada, devolução e cancelamento. */
@RestController
@RequestMapping("/api/locadora/pedidos")
public class PedidoLocadoraController {

    private final PedidoLocadoraService service;

    public PedidoLocadoraController(PedidoLocadoraService service) {
        this.service = service;
    }

    // status: lista separada por vírgula (ex.: EM_ANALISE,APROVADO); sem ele, traz todos
    @GetMapping
    public Page<PedidoResponse> listar(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.listar(UsuarioLogado.de(jwt), status, page, size);
    }

    @PatchMapping("/{id}/avaliacao")
    public PedidoResponse avaliar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody AvaliacaoRequest dados) {
        return service.avaliar(UsuarioLogado.de(jwt), id, dados);
    }

    @PatchMapping("/{id}/retirada")
    public PedidoResponse registrarRetirada(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.registrarRetirada(UsuarioLogado.de(jwt), id);
    }

    @PatchMapping("/{id}/devolucao")
    public PedidoResponse registrarDevolucao(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody DevolucaoRequest dados) {
        return service.registrarDevolucao(UsuarioLogado.de(jwt), id, dados);
    }

    @PatchMapping("/{id}/cancelar")
    public PedidoResponse cancelar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.cancelar(UsuarioLogado.de(jwt), id);
    }
}

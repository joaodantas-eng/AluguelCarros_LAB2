package br.pucminas.aluguelcarros.contrato;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import br.pucminas.aluguelcarros.dto.PedidoResponse;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Contrato dos pedidos da locadora (dono e atendente). Pedido de outra locadora é 404. */
@RestController
@RequestMapping("/api/locadora")
public class ContratoEquipeController {

    private final ContratoService service;

    public ContratoEquipeController(ContratoService service) {
        this.service = service;
    }

    // versao=cliente (para a locadora assinar) ou versao=final
    @GetMapping("/pedidos/{id}/contrato")
    public ResponseEntity<byte[]> baixar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestParam String versao) {
        return ContratoClienteController.pdf(service.baixarDaEquipe(UsuarioLogado.de(jwt), id, versao),
                "contrato-pedido-" + id + "-" + versao + ".pdf");
    }

    @PostMapping("/pedidos/{id}/contrato/assinado")
    public PedidoResponse enviarAssinado(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestPart("arquivo") MultipartFile arquivo) {
        return service.enviarDaEquipe(UsuarioLogado.de(jwt), id, arquivo);
    }

    @PatchMapping("/pedidos/{id}/contrato/balcao")
    public PedidoResponse marcarBalcao(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.marcarBalcao(UsuarioLogado.de(jwt), id);
    }

    // Busca de contratos assinados (também depois que o cliente excluiu a conta), 20 por página
    @GetMapping("/contratos")
    public Page<ContratoResumoResponse> buscar(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String busca, @RequestParam(defaultValue = "0") int page) {
        return service.buscar(UsuarioLogado.de(jwt), busca, page);
    }
}

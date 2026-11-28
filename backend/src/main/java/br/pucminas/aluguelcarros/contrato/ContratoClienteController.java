package br.pucminas.aluguelcarros.contrato;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import br.pucminas.aluguelcarros.dto.PedidoResponse;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Contrato de locação do cliente logado (perfil CLIENTE). */
@RestController
@RequestMapping("/api/cliente/pedidos")
public class ContratoClienteController {

    private final ContratoService service;

    public ContratoClienteController(ContratoService service) {
        this.service = service;
    }

    @PostMapping("/{id}/contrato")
    public ResponseEntity<byte[]> gerar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestBody DadosContratoRequest dados) {
        return pdf(service.gerar(UsuarioLogado.de(jwt), id, dados), "contrato-pedido-" + id + ".pdf");
    }

    @PostMapping("/{id}/contrato/assinado")
    public PedidoResponse enviarAssinado(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestPart("arquivo") MultipartFile arquivo) {
        return service.enviarDoCliente(UsuarioLogado.de(jwt), id, arquivo);
    }

    @GetMapping("/{id}/contrato")
    public ResponseEntity<byte[]> baixar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return pdf(service.baixarDoCliente(UsuarioLogado.de(jwt), id), "contrato-pedido-" + id + "-assinado.pdf");
    }

    /** PDF para baixar: nunca em cache compartilhado. */
    static ResponseEntity<byte[]> pdf(byte[] bytes, String nome) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nome).build().toString())
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(bytes);
    }
}

package br.pucminas.aluguelcarros.vistoria;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import br.pucminas.aluguelcarros.midia.ArquivoDeImagem;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/**
 * Vistoria do pedido. A equipe (dono e atendente) vê, envia e apaga; o cliente só vê as do próprio pedido.
 * As fotos não são públicas: os bytes saem só com o token e não ficam em cache compartilhado.
 */
@RestController
public class VistoriaController {

    private static final String SEM_CACHE = "private, no-store";

    private final VistoriaService service;

    public VistoriaController(VistoriaService service) {
        this.service = service;
    }

    // ---------- equipe ----------

    @GetMapping("/api/locadora/pedidos/{id}/vistoria")
    public VistoriaResponse vistoriaDaEquipe(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.vistoriaDaEquipe(UsuarioLogado.de(jwt), id);
    }

    @PostMapping("/api/locadora/pedidos/{id}/vistoria")
    public ResponseEntity<FotoVistoriaResponse> adicionar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestParam(value = "momento", required = false) String momento,
            @RequestPart("arquivo") MultipartFile arquivo) {
        FotoVistoriaResponse foto = service.adicionar(UsuarioLogado.de(jwt), id, momento, arquivo);
        return ResponseEntity.status(HttpStatus.CREATED).body(foto);
    }

    @GetMapping("/api/locadora/pedidos/{id}/vistoria/{fotoId}")
    public ResponseEntity<byte[]> fotoDaEquipe(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @PathVariable Long fotoId) {
        return resposta(service.fotoDaEquipe(UsuarioLogado.de(jwt), id, fotoId));
    }

    @DeleteMapping("/api/locadora/pedidos/{id}/vistoria/{fotoId}")
    public ResponseEntity<Void> apagar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @PathVariable Long fotoId) {
        service.apagar(UsuarioLogado.de(jwt), id, fotoId);
        return ResponseEntity.noContent().build();
    }

    // ---------- cliente ----------

    @GetMapping("/api/cliente/pedidos/{id}/vistoria")
    public VistoriaResponse vistoriaDoCliente(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.vistoriaDoCliente(UsuarioLogado.de(jwt), id);
    }

    @GetMapping("/api/cliente/pedidos/{id}/vistoria/{fotoId}")
    public ResponseEntity<byte[]> fotoDoCliente(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @PathVariable Long fotoId) {
        return resposta(service.fotoDoCliente(UsuarioLogado.de(jwt), id, fotoId));
    }

    private static ResponseEntity<byte[]> resposta(ArquivoDeImagem imagem) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagem.tipoMime()))
                .header(HttpHeaders.CACHE_CONTROL, SEM_CACHE)
                .body(imagem.bytes());
    }
}

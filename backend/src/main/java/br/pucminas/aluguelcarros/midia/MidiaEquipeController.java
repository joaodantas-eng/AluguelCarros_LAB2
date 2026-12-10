package br.pucminas.aluguelcarros.midia;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import br.pucminas.aluguelcarros.locadora.ConfiguracoesResponse;
import br.pucminas.aluguelcarros.locadora.ConfiguracoesService;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Fotos dos carros vistas, enviadas e mudadas (dono e atendente) e do logo (só o dono). Sempre pela locadora do token. */
@RestController
@RequestMapping("/api/locadora")
public class MidiaEquipeController {

    // A foto nunca muda de conteúdo, mas só a equipe da locadora pode ver: nada de cache compartilhado
    private static final String CACHE_PRIVADO = "private, max-age=86400";

    private final MidiaService midia;
    private final ConfiguracoesService configuracoes;

    public MidiaEquipeController(MidiaService midia, ConfiguracoesService configuracoes) {
        this.midia = midia;
        this.configuracoes = configuracoes;
    }

    @PostMapping("/automoveis/{id}/fotos")
    public ResponseEntity<FotoResponse> adicionarFoto(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestPart("arquivo") MultipartFile arquivo) {
        FotoResponse foto = midia.adicionarFoto(UsuarioLogado.de(jwt).locadoraId(), id, arquivo);
        return ResponseEntity.status(HttpStatus.CREATED).body(foto);
    }

    /** Bytes da foto para as telas da equipe, inclusive de carro desativado (a rota pública some com o carro). */
    @GetMapping("/automoveis/{id}/fotos/{fotoId}")
    public ResponseEntity<byte[]> foto(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long fotoId) {
        ArquivoDeImagem imagem = midia.fotoDaEquipe(UsuarioLogado.de(jwt).locadoraId(), id, fotoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagem.tipoMime()))
                .header(HttpHeaders.CACHE_CONTROL, CACHE_PRIVADO)
                .body(imagem.bytes());
    }

    @PutMapping("/automoveis/{id}/fotos/ordem")
    public List<FotoResponse> reordenar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody OrdemFotosRequest dados) {
        return midia.reordenar(UsuarioLogado.de(jwt).locadoraId(), id, dados.ids());
    }

    @DeleteMapping("/automoveis/{id}/fotos/{fotoId}")
    public ResponseEntity<Void> apagarFoto(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @PathVariable Long fotoId) {
        midia.apagarFoto(UsuarioLogado.de(jwt).locadoraId(), id, fotoId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/configuracoes/logo")
    @PreAuthorize("hasRole('DONO')")
    public ConfiguracoesResponse trocarLogo(@AuthenticationPrincipal Jwt jwt, @RequestPart("arquivo") MultipartFile arquivo) {
        Long locadoraId = UsuarioLogado.de(jwt).locadoraId();
        midia.trocarLogo(locadoraId, arquivo);
        return configuracoes.buscar(locadoraId);
    }

    @DeleteMapping("/configuracoes/logo")
    @PreAuthorize("hasRole('DONO')")
    public ResponseEntity<Void> apagarLogo(@AuthenticationPrincipal Jwt jwt) {
        midia.apagarLogo(UsuarioLogado.de(jwt).locadoraId());
        return ResponseEntity.noContent().build();
    }
}

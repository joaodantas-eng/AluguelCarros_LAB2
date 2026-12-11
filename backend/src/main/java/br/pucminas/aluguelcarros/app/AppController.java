package br.pucminas.aluguelcarros.app;

import java.time.Duration;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.vitrine.LocadoraPublicaResponse;

/**
 * Instalar como app (sem login). A vitrine de cada locadora vira um app com o nome, a cor e o logo dela;
 * a área da equipe vira o app "AlugaCar Equipe". Rotas da vitrine no mesmo prefixo público /api/l/{slug}.
 */
@RestController
public class AppController {

    static final MediaType MANIFEST = MediaType.parseMediaType("application/manifest+json");
    static final String NOME_DA_EQUIPE = "AlugaCar Equipe";

    // O nome, a cor e o logo podem mudar: o navegador guarda por pouco tempo e depois confere
    private static final CacheControl CACHE_CURTO = CacheControl.maxAge(Duration.ofHours(1)).cachePublic();

    private final LocadoraRepository locadoras;
    private final GeradorDeIcone icones;

    public AppController(LocadoraRepository locadoras, GeradorDeIcone icones) {
        this.locadoras = locadoras;
        this.icones = icones;
    }

    @GetMapping("/api/l/{slug}/manifest.webmanifest")
    @Transactional(readOnly = true)
    public ResponseEntity<ManifestResponse> manifestDaVitrine(@PathVariable String slug) {
        Locadora locadora = locadoras.findBySlugAndAtivaTrue(slug)
                .orElseThrow(() -> new NaoEncontradoException("Locadora não encontrada"));
        String cor = LocadoraPublicaResponse.corDe(locadora).brand();
        return manifest(ManifestResponse.de(locadora.getNome(), "/l/" + locadora.getSlug(), cor,
                "/api/l/" + locadora.getSlug()));
    }

    @GetMapping("/api/l/{slug}/icone-{tamanho}.png")
    public ResponseEntity<byte[]> iconeDaVitrine(@PathVariable String slug, @PathVariable String tamanho) {
        return png(icones.daLocadora(slug, tamanho(tamanho)));
    }

    @GetMapping("/api/app/equipe.webmanifest")
    public ResponseEntity<ManifestResponse> manifestDaEquipe() {
        return manifest(ManifestResponse.de(NOME_DA_EQUIPE, "/equipe", "#111111", "/api/app"));
    }

    @GetMapping("/api/app/icone-{tamanho}.png")
    public ResponseEntity<byte[]> iconeDaEquipe(@PathVariable String tamanho) {
        return png(icones.daEquipe(tamanho(tamanho)));
    }

    // Tamanho que não é número (ou não é 192/512) é 404, não 400: a URL simplesmente não existe
    private static int tamanho(String texto) {
        if (!texto.matches("[1-9]\\d{0,3}")) {
            throw new NaoEncontradoException("Ícone não encontrado");
        }
        return Integer.parseInt(texto);
    }

    private static ResponseEntity<ManifestResponse> manifest(ManifestResponse corpo) {
        return ResponseEntity.ok().contentType(MANIFEST).cacheControl(CACHE_CURTO).body(corpo);
    }

    private static ResponseEntity<byte[]> png(byte[] bytes) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CACHE_CURTO).body(bytes);
    }
}

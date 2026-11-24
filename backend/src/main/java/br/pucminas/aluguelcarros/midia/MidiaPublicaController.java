package br.pucminas.aluguelcarros.midia;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Fotos e logo na vitrine pública (sem login). Só GET: não existe nenhuma rota pública de escrita. */
@RestController
@RequestMapping("/api/l/{slug}")
public class MidiaPublicaController {

    // Uma foto nunca muda de conteúdo e o logo leva ?v= na URL: o navegador pode guardar para sempre
    private static final String CACHE_PARA_SEMPRE = "public, max-age=31536000, immutable";

    private final MidiaService midia;

    public MidiaPublicaController(MidiaService midia) {
        this.midia = midia;
    }

    @GetMapping("/fotos/{fotoId}")
    public ResponseEntity<byte[]> foto(@PathVariable String slug, @PathVariable Long fotoId) {
        return resposta(midia.foto(slug, fotoId));
    }

    @GetMapping("/logo")
    public ResponseEntity<byte[]> logo(@PathVariable String slug) {
        return resposta(midia.logo(slug));
    }

    private static ResponseEntity<byte[]> resposta(ArquivoDeImagem imagem) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagem.tipoMime()))
                .header(HttpHeaders.CACHE_CONTROL, CACHE_PARA_SEMPRE)
                .body(imagem.bytes());
    }
}

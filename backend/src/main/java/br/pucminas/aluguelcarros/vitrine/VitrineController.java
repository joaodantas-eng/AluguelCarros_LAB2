package br.pucminas.aluguelcarros.vitrine;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.dto.TokenResponse;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/** Vitrine pública de cada locadora (sem login), identificada pelo slug. */
@RestController
@RequestMapping("/api/l/{slug}")
public class VitrineController {

    private final VitrineService service;

    public VitrineController(VitrineService service) {
        this.service = service;
    }

    @GetMapping
    public LocadoraPublicaResponse locadora(@PathVariable String slug) {
        return service.locadora(slug);
    }

    @GetMapping("/automoveis")
    public List<AutomovelVitrineResponse> listar(@PathVariable String slug,
            @RequestParam(required = false) Categoria categoria,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime retirada,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime devolucao,
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) Cambio cambio) {
        return service.listar(slug, categoria, retirada, devolucao, busca, cambio);
    }

    @GetMapping("/resumo")
    public ResumoVitrineResponse resumo(@PathVariable String slug,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime retirada,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime devolucao) {
        return service.resumo(slug, retirada, devolucao);
    }

    @GetMapping("/automoveis/{id}")
    public AutomovelDetalheResponse detalhe(@PathVariable String slug, @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime retirada,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime devolucao) {
        return service.detalhe(slug, id, retirada, devolucao);
    }

    @PostMapping("/clientes")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse cadastrar(@PathVariable String slug, @Valid @RequestBody CadastroClienteRequest dados,
            HttpServletRequest requisicao) {
        return service.cadastrar(slug, dados, requisicao.getRemoteAddr());
    }
}

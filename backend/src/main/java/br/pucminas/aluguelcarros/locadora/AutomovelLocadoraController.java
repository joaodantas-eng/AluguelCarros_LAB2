package br.pucminas.aluguelcarros.locadora;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.exception.AcessoNegadoException;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Frota da locadora (dono e atendente). Sempre filtrada pela locadora do token. */
@RestController
@RequestMapping("/api/locadora/automoveis")
public class AutomovelLocadoraController {

    private final AutomovelLocadoraService service;

    public AutomovelLocadoraController(AutomovelLocadoraService service) {
        this.service = service;
    }

    @GetMapping
    public Page<AutomovelLocadoraResponse> listar(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.listar(UsuarioLogado.de(jwt), page, size);
    }

    @GetMapping("/{id}")
    public AutomovelLocadoraResponse buscar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.buscar(UsuarioLogado.de(jwt), id);
    }

    @PostMapping
    public ResponseEntity<AutomovelLocadoraResponse> criar(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AutomovelRequest dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(UsuarioLogado.de(jwt), dados));
    }

    @PutMapping("/{id}")
    public AutomovelLocadoraResponse atualizar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody AutomovelRequest dados) {
        return service.atualizar(UsuarioLogado.de(jwt), id, dados);
    }

    // Só o dono devolve um carro desativado à vitrine
    @PostMapping("/{id}/reativar")
    public AutomovelLocadoraResponse reativar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        UsuarioLogado logado = UsuarioLogado.de(jwt);
        if (!UsuarioLogado.DONO.equals(logado.perfil())) {
            throw new AcessoNegadoException("Só o dono pode reativar um carro");
        }
        return service.reativar(logado, id);
    }

    // Sem pedidos nem multas: exclui (204). Com pedidos ou multas: só desativa e devolve o carro (200)
    @DeleteMapping("/{id}")
    public ResponseEntity<AutomovelLocadoraResponse> excluir(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.excluir(UsuarioLogado.de(jwt), id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}

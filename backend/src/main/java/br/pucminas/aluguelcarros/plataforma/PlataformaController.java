package br.pucminas.aluguelcarros.plataforma;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.consultas.BrasilApiClient;
import br.pucminas.aluguelcarros.consultas.EmpresaResponse;
import br.pucminas.aluguelcarros.locadora.AtivoRequest;
import br.pucminas.aluguelcarros.locadora.SenhaProvisoriaResponse;
import jakarta.validation.Valid;

/** Painel do administrador da plataforma (só o perfil ADMIN; ver SecurityConfig). */
@RestController
@RequestMapping("/api/plataforma")
public class PlataformaController {

    private final PlataformaService service;
    private final BrasilApiClient brasilApi;

    public PlataformaController(PlataformaService service, BrasilApiClient brasilApi) {
        this.service = service;
        this.brasilApi = brasilApi;
    }

    @GetMapping("/locadoras")
    public List<LocadoraDaPlataformaResponse> listar() {
        return service.listar();
    }

    @PostMapping("/locadoras")
    @ResponseStatus(HttpStatus.CREATED)
    public LocadoraCriadaResponse cadastrar(@Valid @RequestBody NovaLocadoraRequest dados) {
        return service.cadastrar(dados);
    }

    @PatchMapping("/locadoras/{id}/ativo")
    public LocadoraDaPlataformaResponse mudarAtivo(@PathVariable Long id, @Valid @RequestBody AtivoRequest dados) {
        return service.mudarAtivo(id, dados.ativo());
    }

    // O dono que esqueceu a senha: ninguém dentro da locadora consegue gerar outra para ele
    @PostMapping("/locadoras/{id}/senha-do-dono")
    public SenhaProvisoriaResponse gerarSenhaDoDono(@PathVariable Long id) {
        return service.gerarSenhaDoDono(id);
    }

    @GetMapping("/cnpj/{cnpj}")
    public EmpresaResponse cnpj(@PathVariable String cnpj) {
        return brasilApi.cnpj(cnpj);
    }
}

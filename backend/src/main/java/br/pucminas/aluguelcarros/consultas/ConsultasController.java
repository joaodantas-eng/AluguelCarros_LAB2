package br.pucminas.aluguelcarros.consultas;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Consultas gratuitas (FIPE, CEP, CNPJ) para a equipe preencher cadastros sem digitar. */
@RestController
@RequestMapping("/api/locadora/consultas")
public class ConsultasController {

    private final FipeClient fipe;
    private final BrasilApiClient brasilApi;

    public ConsultasController(FipeClient fipe, BrasilApiClient brasilApi) {
        this.fipe = fipe;
        this.brasilApi = brasilApi;
    }

    @GetMapping("/fipe/marcas")
    public List<OpcaoFipe> marcas() {
        return fipe.marcas();
    }

    @GetMapping("/fipe/marcas/{marca}/modelos")
    public List<OpcaoFipe> modelos(@PathVariable String marca) {
        return fipe.modelos(marca);
    }

    @GetMapping("/fipe/marcas/{marca}/modelos/{modelo}/anos")
    public List<OpcaoFipe> anos(@PathVariable String marca, @PathVariable String modelo) {
        return fipe.anos(marca, modelo);
    }

    @GetMapping("/fipe/marcas/{marca}/modelos/{modelo}/anos/{ano}")
    public VeiculoFipe veiculo(@PathVariable String marca, @PathVariable String modelo, @PathVariable String ano) {
        return fipe.veiculo(marca, modelo, ano);
    }

    @GetMapping("/cep/{cep}")
    public EnderecoResponse cep(@PathVariable String cep) {
        return brasilApi.cep(cep);
    }

    @GetMapping("/cnpj/{cnpj}")
    @PreAuthorize("hasRole('DONO')")
    public EmpresaResponse cnpj(@PathVariable String cnpj) {
        return brasilApi.cnpj(cnpj);
    }
}

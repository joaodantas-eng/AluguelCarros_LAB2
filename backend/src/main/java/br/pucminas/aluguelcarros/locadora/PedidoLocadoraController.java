package br.pucminas.aluguelcarros.locadora;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.dto.PedidoResponse;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/**
 * Pedidos da locadora (dono e atendente): listar, avaliar, retirada, devolução (com prévia; só o dono corrige uma
 * devolução já registrada), pagamento do aluguel e dos extras, e cancelamento.
 */
@RestController
@RequestMapping("/api/locadora/pedidos")
public class PedidoLocadoraController {

    private final PedidoLocadoraService service;

    public PedidoLocadoraController(PedidoLocadoraService service) {
        this.service = service;
    }

    // Números do painel do dia: retiradas e devoluções de hoje e pedidos esperando resposta
    @GetMapping("/resumo-do-dia")
    public ResumoDoDia resumoDoDia(@AuthenticationPrincipal Jwt jwt) {
        return service.resumoDoDia(UsuarioLogado.de(jwt));
    }

    // status: lista separada por vírgula (ex.: EM_ANALISE,APROVADO); sem ele, traz todos.
    // dia: "retirada" ou "devolucao" (só os de hoje); quando vem, vale no lugar do status.
    // numero: o número do pedido (a agenda abre a tela assim); quando vem, vale no lugar dos outros.
    // busca: pedaço do nome do cliente (sem diferenciar maiúsculas) ou o começo do CPF (só dígitos); combina com
    // status ou dia.
    @GetMapping
    public Page<PedidoResponse> listar(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String status,
            @RequestParam(required = false) String dia, @RequestParam(required = false) Long numero,
            @RequestParam(required = false) String busca, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.listar(UsuarioLogado.de(jwt), status, dia, numero, busca, page, size);
    }

    @PatchMapping("/{id}/avaliacao")
    public PedidoResponse avaliar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody AvaliacaoRequest dados) {
        return service.avaliar(UsuarioLogado.de(jwt), id, dados);
    }

    @PatchMapping("/{id}/retirada")
    public PedidoResponse registrarRetirada(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody(required = false) RetiradaRequest dados) {
        // Sem corpo continua valendo, como antes: retirada sem km nem combustível
        return service.registrarRetirada(UsuarioLogado.de(jwt), id,
                dados == null ? new RetiradaRequest(null, null) : dados);
    }

    @PatchMapping("/{id}/devolucao")
    public PedidoResponse registrarDevolucao(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody DevolucaoRequest dados) {
        return service.registrarDevolucao(UsuarioLogado.de(jwt), id, dados);
    }

    // Mesmo cálculo da devolução, sem gravar nada: a equipe vê o km rodado e os extras antes de confirmar
    @PostMapping("/{id}/devolucao/previa")
    public PreviaDevolucaoResponse previaDaDevolucao(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody DevolucaoRequest dados) {
        return service.previaDaDevolucao(UsuarioLogado.de(jwt), id, dados);
    }

    @PatchMapping("/{id}/pagamento-extras")
    public PedidoResponse registrarPagamentoDosExtras(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody PagamentoPedidoRequest dados) {
        return service.registrarPagamentoDosExtras(UsuarioLogado.de(jwt), id, dados.pago());
    }

    @PatchMapping("/{id}/pagamento")
    public PedidoResponse registrarPagamento(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody PagamentoPedidoRequest dados) {
        return service.registrarPagamento(UsuarioLogado.de(jwt), id, dados.pago());
    }

    @PatchMapping("/{id}/cancelar")
    public PedidoResponse cancelar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.cancelar(UsuarioLogado.de(jwt), id);
    }
}

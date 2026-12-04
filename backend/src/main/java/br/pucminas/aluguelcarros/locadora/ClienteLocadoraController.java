package br.pucminas.aluguelcarros.locadora;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.SituacaoCliente;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.validation.Valid;

/** Tela de clientes da equipe: lista só os clientes da própria locadora. */
@RestController
@RequestMapping("/api/locadora/clientes")
public class ClienteLocadoraController {

    private final ClienteRepository clientes;
    private final PedidoRepository pedidos;
    private final SenhaProvisoriaService senhasProvisorias;

    public ClienteLocadoraController(ClienteRepository clientes, PedidoRepository pedidos,
            SenhaProvisoriaService senhasProvisorias) {
        this.clientes = clientes;
        this.pedidos = pedidos;
        this.senhasProvisorias = senhasProvisorias;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Page<ClienteResumoResponse> listar(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        PageRequest pagina = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("nome", "id"));
        return clientes.findByLocadoraId(UsuarioLogado.de(jwt).locadoraId(), pagina)
                .map(c -> ClienteResumoResponse.de(c, pedidos.countByClienteId(c.getId())));
    }

    // A equipe só aprova ou bloqueia; "aguardando" é o estado de quem acabou de se cadastrar
    @PatchMapping("/{id}/situacao")
    @Transactional
    public ClienteResumoResponse mudarSituacao(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody SituacaoClienteRequest dados) {
        if (dados.situacao() == SituacaoCliente.AGUARDANDO) {
            throw new RegraNegocioException("Escolha aprovar ou bloquear");
        }
        Cliente cliente = clientes.findByIdAndLocadoraId(id, UsuarioLogado.de(jwt).locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Cliente não encontrado"));
        cliente.setSituacao(dados.situacao());
        return ClienteResumoResponse.de(cliente, pedidos.countByClienteId(cliente.getId()));
    }

    // Dono e atendente: a senha sai só nesta resposta (a equipe manda ao cliente pelo WhatsApp)
    @PostMapping("/{id}/senha-provisoria")
    public SenhaProvisoriaResponse gerarSenhaProvisoria(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return senhasProvisorias.gerar(UsuarioLogado.de(jwt).locadoraId(), id);
    }
}

package br.pucminas.aluguelcarros.locadora;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/** Tela de clientes da equipe: lista só os clientes da própria locadora. */
@RestController
@RequestMapping("/api/locadora/clientes")
public class ClienteLocadoraController {

    private final ClienteRepository clientes;
    private final PedidoRepository pedidos;

    public ClienteLocadoraController(ClienteRepository clientes, PedidoRepository pedidos) {
        this.clientes = clientes;
        this.pedidos = pedidos;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Page<ClienteResumoResponse> listar(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        PageRequest pagina = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("nome", "id"));
        return clientes.findByLocadoraId(UsuarioLogado.de(jwt).locadoraId(), pagina)
                .map(c -> ClienteResumoResponse.de(c, pedidos.countByClienteId(c.getId())));
    }
}

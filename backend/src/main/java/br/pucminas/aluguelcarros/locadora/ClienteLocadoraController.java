package br.pucminas.aluguelcarros.locadora;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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

import br.pucminas.aluguelcarros.comum.Busca;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.SituacaoCliente;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;
import jakarta.persistence.criteria.Predicate;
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

    // situacao: AGUARDANDO, APROVADO ou BLOQUEADO. busca: pedaço do nome (sem diferenciar maiúsculas) ou o começo
    // do CPF ou do celular (só dígitos, com ou sem pontuação). Tudo filtrado no banco; paginação page/size.
    @GetMapping
    @Transactional(readOnly = true)
    public Page<ClienteResumoResponse> listar(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) SituacaoCliente situacao, @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        PageRequest pagina = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("nome", "id"));
        Long locadoraId = UsuarioLogado.de(jwt).locadoraId();
        Page<Cliente> encontrados = clientes.findAll(filtro(locadoraId, situacao, busca), pagina);
        // Os pedidos de toda a página contados numa consulta só
        Map<Long, Long> pedidosPorCliente = new HashMap<>();
        if (!encontrados.isEmpty()) {
            pedidos.contarPorCliente(encontrados.getContent().stream().map(Cliente::getId).toList())
                    .forEach(c -> pedidosPorCliente.put(c.getClienteId(), c.getTotal()));
        }
        return encontrados.map(c -> ClienteResumoResponse.de(c, pedidosPorCliente.getOrDefault(c.getId(), 0L)));
    }

    private static Specification<Cliente> filtro(Long locadoraId, SituacaoCliente situacao, String busca) {
        return (c, consulta, cb) -> {
            List<Predicate> condicoes = new ArrayList<>();
            condicoes.add(cb.equal(c.get("locadora").get("id"), locadoraId));
            if (situacao != null) {
                condicoes.add(cb.equal(c.get("situacao"), situacao));
            }
            String texto = busca == null ? "" : busca.trim();
            if (!texto.isEmpty()) {
                List<Predicate> alternativas = new ArrayList<>();
                alternativas.add(Busca.nomeContem(cb, c.get("nome"), texto));
                if (Busca.pareceNumero(texto)) {
                    String digitos = Busca.soDigitos(texto);
                    alternativas.add(Busca.comecaCom(cb, c.get("cpf"), digitos));
                    alternativas.add(Busca.comecaCom(cb, c.get("celular"), Busca.semCodigoDoPais(digitos)));
                }
                condicoes.add(cb.or(alternativas.toArray(new Predicate[0])));
            }
            return cb.and(condicoes.toArray(new Predicate[0]));
        };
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

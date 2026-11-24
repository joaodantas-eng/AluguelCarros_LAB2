package br.pucminas.aluguelcarros.vitrine;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.dto.TokenResponse;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.regras.Cpf;
import br.pucminas.aluguelcarros.regras.Ocupacao;
import br.pucminas.aluguelcarros.regras.RegrasAluguel;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Consultas públicas da vitrine (sem login) e cadastro do cliente. */
@Service
public class VitrineService {

    // Pedidos que seguram o carro; REPROVADO e CANCELADO nunca ocupam
    private static final Set<StatusPedido> STATUS_QUE_OCUPAM = EnumSet.of(
            StatusPedido.EM_ANALISE, StatusPedido.APROVADO, StatusPedido.RETIRADO, StatusPedido.DEVOLVIDO);

    private static final int SENHA_MINIMA = 6;
    private static final String CPF_REPETIDO = "Já existe uma conta com este CPF";

    private final LocadoraRepository locadoras;
    private final AutomovelRepository automoveis;
    private final PedidoRepository pedidos;
    private final ClienteRepository clientes;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final Clock relogio;

    public VitrineService(LocadoraRepository locadoras, AutomovelRepository automoveis, PedidoRepository pedidos,
            ClienteRepository clientes, PasswordEncoder encoder, TokenService tokens, Clock relogio) {
        this.locadoras = locadoras;
        this.automoveis = automoveis;
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.encoder = encoder;
        this.tokens = tokens;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public LocadoraPublicaResponse locadora(String slug) {
        return LocadoraPublicaResponse.de(locadoraAtiva(slug));
    }

    @Transactional(readOnly = true)
    public List<AutomovelVitrineResponse> listar(String slug, Categoria categoria, LocalDateTime retirada,
            LocalDateTime devolucao, String busca) {
        Locadora locadora = locadoraAtiva(slug);
        validarPeriodo(retirada, devolucao);
        String termo = busca == null ? "" : busca.trim().toLowerCase(Locale.ROOT);

        return automoveis.findByLocadoraIdAndAtivoTrue(locadora.getId()).stream()
                .filter(a -> categoria == null || a.getCategoria() == categoria)
                .filter(a -> termo.isEmpty() || contem(a.getMarca(), termo) || contem(a.getModelo(), termo))
                .sorted(Comparator.comparing(Automovel::getValorDiaria))
                .map(a -> AutomovelVitrineResponse.de(a, disponibilidade(a, retirada, devolucao)))
                .toList();
    }

    @Transactional(readOnly = true)
    public AutomovelDetalheResponse detalhe(String slug, Long id, LocalDateTime retirada, LocalDateTime devolucao) {
        Locadora locadora = locadoraAtiva(slug);
        validarPeriodo(retirada, devolucao);
        Automovel automovel = automoveis.findByIdAndLocadoraId(id, locadora.getId())
                .filter(Automovel::isAtivo)
                .orElseThrow(() -> new NaoEncontradoException("Carro não encontrado"));
        return AutomovelDetalheResponse.de(automovel, disponibilidade(automovel, retirada, devolucao));
    }

    /**
     * Períodos em que o carro está ocupado (pedidos em análise, aprovados, retirados e devolvidos).
     * Um pedido devolvido só conta enquanto o intervalo depois da devolução real ainda não passou.
     * Reaproveitado pela criação de pedidos.
     */
    @Transactional(readOnly = true)
    public List<Ocupacao> ocupacoesDo(Automovel automovel) {
        int intervalo = automovel.getLocadora().getIntervaloEntreAlugueisDias();
        LocalDate hoje = LocalDate.now(relogio);
        return pedidos.findByAutomovelIdAndStatusIn(automovel.getId(), STATUS_QUE_OCUPAM).stream()
                .map(p -> RegrasAluguel.ocupacaoDe(p, intervalo))
                .filter(o -> o.livreAPartirDe() == null || o.livreAPartirDe().isAfter(hoje))
                .toList();
    }

    @Transactional
    public TokenResponse cadastrar(String slug, CadastroClienteRequest dados) {
        Locadora locadora = locadoraAtiva(slug);
        String cpf = Cpf.normalizar(dados.cpf());
        String celular = dados.celular().replaceAll("\\D", "");
        if (celular.isEmpty()) {
            throw new RegraNegocioException("Informe o celular");
        }
        if (celular.length() < 10 || celular.length() > 11) {
            throw new RegraNegocioException("Celular deve ter DDD e número (10 ou 11 dígitos)");
        }
        if (dados.senha().length() < SENHA_MINIMA) {
            throw new RegraNegocioException("A senha precisa ter pelo menos 6 caracteres");
        }
        if (clientes.existsByLocadoraIdAndCpf(locadora.getId(), cpf)) {
            throw new RegraNegocioException(CPF_REPETIDO);
        }

        Cliente cliente = new Cliente();
        cliente.setNome(dados.nome().trim());
        cliente.setCpf(cpf);
        cliente.setCelular(celular);
        cliente.setSenha(encoder.encode(dados.senha()));
        cliente.setLocadora(locadora);
        try {
            cliente = clientes.saveAndFlush(cliente);
        } catch (DataIntegrityViolationException e) {
            // Dois cadastros simultâneos com o mesmo CPF: o banco barra o segundo
            if (violouUnicidadeDoCpf(e)) {
                throw new RegraNegocioException(CPF_REPETIDO);
            }
            throw e;
        }
        return new TokenResponse(tokens.gerar(cliente), cliente.getNome(), cliente.getPerfil(), locadora.getSlug());
    }

    // Só a constraint do CPF vira "já existe conta"; qualquer outra violação é um erro de verdade
    private static boolean violouUnicidadeDoCpf(DataIntegrityViolationException e) {
        for (Throwable causa = e; causa != null; causa = causa.getCause()) {
            String texto = causa.getMessage();
            if (texto != null && texto.toLowerCase().contains("uk_clientes_locadora_cpf")) {
                return true;
            }
        }
        return false;
    }

    private Locadora locadoraAtiva(String slug) {
        return locadoras.findBySlugAndAtivaTrue(slug)
                .orElseThrow(() -> new NaoEncontradoException("Locadora não encontrada"));
    }

    private static void validarPeriodo(LocalDateTime retirada, LocalDateTime devolucao) {
        if ((retirada == null) != (devolucao == null)) {
            throw new RegraNegocioException("Informe a retirada e a devolução");
        }
    }

    private Disponibilidade disponibilidade(Automovel a, LocalDateTime retirada, LocalDateTime devolucao) {
        if (retirada == null) {
            return Disponibilidade.SEM_DATAS;
        }
        int diarias = RegrasAluguel.quantidadeDiarias(retirada, devolucao);
        Optional<LocalDate> conflito = RegrasAluguel.conflito(retirada, devolucao, ocupacoesDo(a), null);
        LocalDate livreAPartirDe = conflito.filter(d -> !LocalDate.MAX.equals(d)).orElse(null);
        return new Disponibilidade(diarias, RegrasAluguel.valorTotal(a.getValorDiaria(), diarias),
                conflito.isEmpty(), livreAPartirDe);
    }

    private static boolean contem(String texto, String termo) {
        return texto.toLowerCase(Locale.ROOT).contains(termo);
    }
}

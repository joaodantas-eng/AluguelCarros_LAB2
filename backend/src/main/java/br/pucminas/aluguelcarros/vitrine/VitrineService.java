package br.pucminas.aluguelcarros.vitrine;

import java.time.Clock;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.comum.Restricoes;
import br.pucminas.aluguelcarros.dto.TokenResponse;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.midia.FotoResponse;
import br.pucminas.aluguelcarros.midia.MidiaService;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.BloqueioAutomovel;
import br.pucminas.aluguelcarros.model.Cambio;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.regras.Cpf;
import br.pucminas.aluguelcarros.regras.Ocupacao;
import br.pucminas.aluguelcarros.regras.Preco;
import br.pucminas.aluguelcarros.regras.RegrasAluguel;
import br.pucminas.aluguelcarros.regras.Senha;
import br.pucminas.aluguelcarros.repository.AdicionalRepository;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.BloqueioRepository;
import br.pucminas.aluguelcarros.repository.ClienteRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.LimiteDeTentativas;
import br.pucminas.aluguelcarros.seguranca.TokenService;

/** Consultas públicas da vitrine (sem login) e cadastro do cliente. */
@Service
public class VitrineService {

    // Pedidos que seguram o carro; REPROVADO e CANCELADO nunca ocupam. O DEVOLVIDO só segura enquanto o
    // intervalo depois da devolução real não passou (ver inicioDaBuscaDeDevolvidos)
    private static final Set<StatusPedido> STATUS_ATIVOS = EnumSet.of(
            StatusPedido.EM_ANALISE, StatusPedido.APROVADO, StatusPedido.RETIRADO);

    private static final int MAIS_ALUGADOS = 3;
    private static final String CPF_REPETIDO = "Já existe uma conta com este CPF";

    private final LocadoraRepository locadoras;
    private final AutomovelRepository automoveis;
    private final PedidoRepository pedidos;
    private final ClienteRepository clientes;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final Clock relogio;
    private final MidiaService midia;
    private final BloqueioRepository bloqueios;
    private final AdicionalRepository adicionais;
    private final LimiteDeTentativas limite;

    public VitrineService(LocadoraRepository locadoras, AutomovelRepository automoveis, PedidoRepository pedidos,
            ClienteRepository clientes, PasswordEncoder encoder, TokenService tokens, Clock relogio,
            MidiaService midia, BloqueioRepository bloqueios, AdicionalRepository adicionais, LimiteDeTentativas limite) {
        this.locadoras = locadoras;
        this.automoveis = automoveis;
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.encoder = encoder;
        this.tokens = tokens;
        this.relogio = relogio;
        this.midia = midia;
        this.bloqueios = bloqueios;
        this.adicionais = adicionais;
        this.limite = limite;
    }

    @Transactional(readOnly = true)
    public LocadoraPublicaResponse locadora(String slug) {
        return LocadoraPublicaResponse.de(locadoraAtiva(slug));
    }

    @Transactional(readOnly = true)
    public List<AutomovelVitrineResponse> listar(String slug, Categoria categoria, LocalDateTime retirada,
            LocalDateTime devolucao, String busca, Cambio cambio) {
        Locadora locadora = locadoraAtiva(slug);
        validarPeriodo(retirada, devolucao);
        String termo = busca == null ? "" : busca.trim().toLowerCase(Locale.ROOT);

        List<Automovel> carros = automoveis.findByLocadoraIdAndAtivoTrue(locadora.getId()).stream()
                .filter(a -> categoria == null || a.getCategoria() == categoria)
                .filter(a -> cambio == null || a.getCambio() == cambio)
                .filter(a -> termo.isEmpty() || contem(a.getMarca(), termo) || contem(a.getModelo(), termo))
                .sorted(Comparator.comparing(Automovel::getValorDiaria))
                .toList();
        return responder(locadora, carros, retirada, devolucao);
    }

    /** Números da home para o período: livres e menor diária por categoria, no total e os 3 mais alugados. */
    @Transactional(readOnly = true)
    public ResumoVitrineResponse resumo(String slug, LocalDateTime retirada, LocalDateTime devolucao) {
        Locadora locadora = locadoraAtiva(slug);
        if (retirada == null || devolucao == null) {
            throw new RegraNegocioException("Informe a retirada e a devolução");
        }
        List<Automovel> carros = automoveis.findByLocadoraIdAndAtivoTrue(locadora.getId());
        Map<Long, Disponibilidade> disponibilidades = disponibilidades(locadora, carros, retirada, devolucao);
        List<Automovel> livres = carros.stream()
                .filter(a -> Boolean.TRUE.equals(disponibilidades.get(a.getId()).livre()))
                .toList();

        List<CategoriaResumo> categorias = Arrays.stream(Categoria.values())
                .map(c -> resumoDe(c, livres.stream().filter(a -> a.getCategoria() == c).toList()))
                .toList();

        // Mais pedidos primeiro; empate: menor diária, depois menor id
        Map<Long, Long> pedidosPorCarro = pedidos.contarPorCarro(locadora.getId()).stream()
                .collect(Collectors.toMap(PedidoRepository.ContagemPorCarro::getAutomovelId,
                        PedidoRepository.ContagemPorCarro::getTotal));
        List<Automovel> top = carros.stream()
                .sorted(Comparator.<Automovel, Long>comparing(a -> pedidosPorCarro.getOrDefault(a.getId(), 0L)).reversed()
                        .thenComparing(Automovel::getValorDiaria)
                        .thenComparing(Automovel::getId))
                .limit(MAIS_ALUGADOS)
                .toList();
        return new ResumoVitrineResponse(categorias, resumoDe(null, livres),
                responder(locadora, top, retirada, devolucao));
    }

    private static CategoriaResumo resumoDe(Categoria categoria, List<Automovel> livres) {
        BigDecimal menor = livres.stream().map(Automovel::getValorDiaria).min(Comparator.naturalOrder()).orElse(null);
        return new CategoriaResumo(categoria, livres.size(), menor);
    }

    // Monta a lista com fotos e ocupação carregadas uma vez para todos os carros (sem consulta por carro)
    private List<AutomovelVitrineResponse> responder(Locadora locadora, List<Automovel> carros,
            LocalDateTime retirada, LocalDateTime devolucao) {
        if (carros.isEmpty()) {
            return List.of();
        }
        Map<Long, Disponibilidade> disponibilidades = disponibilidades(locadora, carros, retirada, devolucao);
        Map<Long, List<FotoResponse>> fotos = midia.fotosDe(carros.stream().map(Automovel::getId).toList(),
                locadora.getSlug());
        return carros.stream()
                .map(a -> AutomovelVitrineResponse.de(a, disponibilidades.get(a.getId()), capaDe(fotos.get(a.getId()))))
                .toList();
    }

    private static String capaDe(List<FotoResponse> fotos) {
        return fotos == null || fotos.isEmpty() ? null : fotos.get(0).url();
    }

    @Transactional(readOnly = true)
    public AutomovelDetalheResponse detalhe(String slug, Long id, LocalDateTime retirada, LocalDateTime devolucao) {
        Locadora locadora = locadoraAtiva(slug);
        validarPeriodo(retirada, devolucao);
        Automovel automovel = automoveis.findByIdAndLocadoraId(id, locadora.getId())
                .filter(Automovel::isAtivo)
                .orElseThrow(() -> new NaoEncontradoException("Carro não encontrado"));
        return AutomovelDetalheResponse.de(automovel, disponibilidade(automovel, retirada, devolucao, ocupacoesDo(automovel)),
                midia.fotosDe(automovel.getId(), slug),
                adicionais.findByLocadoraIdAndAtivoTrueOrderByOrdemAscIdAsc(locadora.getId()).stream()
                        .map(AdicionalPublicoResponse::de).toList());
    }

    /**
     * Períodos em que o carro está ocupado: pedidos em análise, aprovados, retirados e devolvidos, e os
     * bloqueios por datas. Um pedido devolvido só conta enquanto o intervalo depois da devolução real ainda
     * não passou; depois de um bloqueio não há intervalo. Reaproveitado pela criação de pedidos.
     */
    @Transactional(readOnly = true)
    public List<Ocupacao> ocupacoesDo(Automovel automovel) {
        return ocupacoesDe(automovel, pedidos.ocupantesDoCarro(automovel.getId(), STATUS_ATIVOS, StatusPedido.DEVOLVIDO,
                        inicioDaBuscaDeDevolvidos(automovel.getLocadora())),
                bloqueios.findByAutomovelIdAndFimAfterOrderByInicioAsc(automovel.getId(), inicioDeHoje()));
    }

    private List<Ocupacao> ocupacoesDe(Automovel automovel, List<PedidoAluguel> pedidosDoCarro,
            List<BloqueioAutomovel> bloqueiosDoCarro) {
        int intervalo = automovel.getLocadora().getIntervaloEntreAlugueisDias();
        LocalDate hoje = LocalDate.now(relogio);
        List<Ocupacao> ocupacoes = new ArrayList<>();
        pedidosDoCarro.forEach(p -> ocupacoes.add(RegrasAluguel.ocupacaoDe(p, intervalo)));
        bloqueiosDoCarro.forEach(b -> ocupacoes.add(RegrasAluguel.ocupacaoDoBloqueio(b.getInicio(), b.getFim())));
        return ocupacoes.stream()
                .filter(o -> o.livreAPartirDe() == null || o.livreAPartirDe().isAfter(hoje))
                .toList();
    }

    // Um devolvido deixa de ocupar quando o dia da devolução real + intervalo já passou (livre a partir de hoje);
    // então só entra quem devolveu de (hoje - intervalo + 1 dia) em diante
    private LocalDateTime inicioDaBuscaDeDevolvidos(Locadora locadora) {
        return LocalDate.now(relogio).minusDays(locadora.getIntervaloEntreAlugueisDias() - 1L).atStartOfDay();
    }

    // Um bloqueio que terminou antes de hoje não ocupa mais nada
    private LocalDateTime inicioDeHoje() {
        return LocalDate.now(relogio).atStartOfDay();
    }

    @Transactional
    public TokenResponse cadastrar(String slug, CadastroClienteRequest dados, String ip) {
        Locadora locadora = locadoraAtiva(slug);
        String cpf = Cpf.exigirValido(dados.cpf());
        String celular = dados.celular().replaceAll("\\D", "");
        if (celular.isEmpty()) {
            throw new RegraNegocioException("Informe o celular");
        }
        if (celular.length() < 10 || celular.length() > 11) {
            throw new RegraNegocioException("Celular deve ter DDD e número (10 ou 11 dígitos)");
        }
        Senha.conferirNova(dados.senha());
        // Depois das conferências: dado errado ou CPF já cadastrado não gasta o limite de 5 cadastros por hora do IP
        if (clientes.existsByLocadoraIdAndCpf(locadora.getId(), cpf)) {
            throw new RegraNegocioException(CPF_REPETIDO);
        }
        limite.reservarCadastro(ip);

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
            if (Restricoes.violou(e, "uk_clientes_locadora_cpf")) {
                throw new RegraNegocioException(CPF_REPETIDO);
            }
            throw e;
        }
        return new TokenResponse(tokens.gerar(cliente), cliente.getNome(), cliente.getPerfil(), locadora.getSlug());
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

    // Sem datas, ninguém precisa de ocupação; com datas, os pedidos e os bloqueios de todos os carros vêm
    // numa consulta cada (sem consulta por carro)
    private Map<Long, Disponibilidade> disponibilidades(Locadora locadora, Collection<Automovel> carros,
            LocalDateTime retirada, LocalDateTime devolucao) {
        Map<Long, Disponibilidade> resultado = new HashMap<>();
        if (retirada == null) {
            carros.forEach(a -> resultado.put(a.getId(), Disponibilidade.SEM_DATAS));
            return resultado;
        }
        Map<Long, List<PedidoAluguel>> pedidosPorCarro = carros.isEmpty() ? Map.of()
                : pedidos.ocupantesDosCarros(carros.stream().map(Automovel::getId).toList(), STATUS_ATIVOS,
                        StatusPedido.DEVOLVIDO, inicioDaBuscaDeDevolvidos(locadora)).stream()
                        .collect(Collectors.groupingBy(p -> p.getAutomovel().getId()));
        Map<Long, List<BloqueioAutomovel>> bloqueiosPorCarro = carros.isEmpty() ? Map.of()
                : bloqueios.findByAutomovelIdInAndFimAfter(carros.stream().map(Automovel::getId).toList(),
                        inicioDeHoje()).stream()
                        .collect(Collectors.groupingBy(b -> b.getAutomovel().getId()));
        for (Automovel a : carros) {
            List<Ocupacao> ocupacoes = ocupacoesDe(a, pedidosPorCarro.getOrDefault(a.getId(), List.of()),
                    bloqueiosPorCarro.getOrDefault(a.getId(), List.of()));
            resultado.put(a.getId(), disponibilidade(a, retirada, devolucao, ocupacoes));
        }
        return resultado;
    }

    private static Disponibilidade disponibilidade(Automovel a, LocalDateTime retirada, LocalDateTime devolucao,
            List<Ocupacao> ocupacoes) {
        if (retirada == null) {
            return Disponibilidade.SEM_DATAS;
        }
        int diarias = RegrasAluguel.quantidadeDiarias(retirada, devolucao);
        Optional<LocalDate> conflito = RegrasAluguel.conflito(retirada, devolucao, ocupacoes, null);
        LocalDate livreAPartirDe = conflito.filter(d -> !LocalDate.MAX.equals(d)).orElse(null);
        // O mesmo cálculo do pedido (DisponibilidadeService), com os descontos da locadora
        Preco preco = RegrasAluguel.valorTotal(a.getValorDiaria(), diarias, a.getLocadora().getDescontoSemanaPct(),
                a.getLocadora().getDescontoMesPct());
        return new Disponibilidade(diarias, preco.total(), preco.descontoPct(), preco.valorDesconto(),
                preco.faixaDescontoDias(), conflito.isEmpty(), livreAPartirDe);
    }

    private static boolean contem(String texto, String termo) {
        return texto.toLowerCase(Locale.ROOT).contains(termo);
    }
}

package br.pucminas.aluguelcarros.locadora;

import java.time.Clock;
import java.time.Year;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.contrato.ContratoService;
import br.pucminas.aluguelcarros.exception.AcessoNegadoException;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.midia.FotoAutomovelRepository;
import br.pucminas.aluguelcarros.midia.FotoResponse;
import br.pucminas.aluguelcarros.midia.MidiaService;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.SituacaoMulta;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.BloqueioRepository;
import br.pucminas.aluguelcarros.repository.LembreteManutencaoRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.MultaRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

@Service
public class AutomovelLocadoraService {

    static final String PLACA_REPETIDA = "Já existe um carro com esta placa";
    static final String FROTA_REPETIDA = "Já existe um carro com este número de frota";
    private static final int ANO_MINIMO = 1990;
    private static final int MAXIMO_ITENS = 10;
    private static final int MAXIMO_CARACTERES_ITEM = 60;

    private final AutomovelRepository automoveis;
    private final LocadoraRepository locadoras;
    private final PedidoRepository pedidos;
    private final FotoAutomovelRepository fotos;
    private final MidiaService midia;
    private final ContratoService contratos;
    private final Clock relogio;
    private final BloqueioRepository bloqueios;
    private final LembreteManutencaoRepository lembretes;
    private final MultaRepository multas;
    private final ManutencaoService manutencao;

    public AutomovelLocadoraService(AutomovelRepository automoveis, LocadoraRepository locadoras,
            PedidoRepository pedidos, FotoAutomovelRepository fotos, MidiaService midia, ContratoService contratos,
            Clock relogio, BloqueioRepository bloqueios, LembreteManutencaoRepository lembretes,
            MultaRepository multas, ManutencaoService manutencao) {
        this.automoveis = automoveis;
        this.locadoras = locadoras;
        this.pedidos = pedidos;
        this.fotos = fotos;
        this.midia = midia;
        this.contratos = contratos;
        this.relogio = relogio;
        this.bloqueios = bloqueios;
        this.lembretes = lembretes;
        this.multas = multas;
        this.manutencao = manutencao;
    }

    @Transactional(readOnly = true)
    public Page<AutomovelLocadoraResponse> listar(UsuarioLogado logado, int page, int size) {
        Page<Automovel> carros = automoveis.findByLocadoraId(logado.locadoraId(),
                pagina(page, size, Sort.by("numeroFrota")));
        // Fotos de todos os carros da página numa consulta só
        Map<Long, List<FotoResponse>> fotosDosCarros = midia.fotosDe(
                carros.getContent().stream().map(Automovel::getId).toList(), logado.slug());
        // Avisos de manutenção e multas de todos os carros da locadora em consultas agregadas (sem uma por carro)
        Map<Long, Long> vencendo = manutencao.vencendoPorCarro(logado.locadoraId());
        Map<Long, Long> pendentes = multasPendentesPorCarro(logado.locadoraId());
        return carros.map(c -> AutomovelLocadoraResponse.de(c, fotosDosCarros.get(c.getId()),
                vencendo.getOrDefault(c.getId(), 0L), pendentes.getOrDefault(c.getId(), 0L)));
    }

    // Página nunca negativa e tamanho entre 1 e 100
    static PageRequest pagina(int page, int size, Sort ordem) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), ordem);
    }

    @Transactional(readOnly = true)
    public AutomovelLocadoraResponse buscar(UsuarioLogado logado, Long id) {
        return resposta(carroDaLocadora(logado, id), logado);
    }

    @Transactional
    public AutomovelLocadoraResponse criar(UsuarioLogado logado, AutomovelRequest dados) {
        String placa = normalizarPlaca(dados.placa());
        validarAno(dados.ano());
        if (automoveis.existsByLocadoraIdAndPlaca(logado.locadoraId(), placa)) {
            throw new RegraNegocioException(PLACA_REPETIDA);
        }
        if (automoveis.existsByLocadoraIdAndNumeroFrota(logado.locadoraId(), dados.numeroFrota())) {
            throw new RegraNegocioException(FROTA_REPETIDA);
        }
        Locadora locadora = locadoras.findById(logado.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Locadora não encontrada"));
        Automovel carro = new Automovel();
        carro.setLocadora(locadora);
        carro.setAtivo(true);
        copiar(dados, placa, carro);
        return salvar(carro, logado);
    }

    @Transactional
    public AutomovelLocadoraResponse atualizar(UsuarioLogado logado, Long id, AutomovelRequest dados) {
        Automovel carro = carroDaLocadora(logado, id);
        if (!UsuarioLogado.DONO.equals(logado.perfil()) && carro.getValorDiaria().compareTo(dados.valorDiaria()) != 0) {
            throw new AcessoNegadoException("Só o dono pode mudar o valor da diária");
        }
        String placa = normalizarPlaca(dados.placa());
        validarAno(dados.ano());
        if (automoveis.existsByLocadoraIdAndPlacaAndIdNot(logado.locadoraId(), placa, id)) {
            throw new RegraNegocioException(PLACA_REPETIDA);
        }
        if (automoveis.existsByLocadoraIdAndNumeroFrotaAndIdNot(logado.locadoraId(), dados.numeroFrota(), id)) {
            throw new RegraNegocioException(FROTA_REPETIDA);
        }
        copiar(dados, placa, carro);
        return salvar(carro, logado);
    }

    /**
     * Vazio quando o carro foi excluído; com o carro (desativado) quando ele já teve pedidos ou multas
     * (multas de qualquer situação são histórico, como os pedidos). Ao desativar, os pedidos ainda em aberto (em análise ou aprovados) são cancelados.
     */
    @Transactional
    public Optional<AutomovelLocadoraResponse> excluir(UsuarioLogado logado, Long id) {
        Automovel carro = carroDaLocadora(logado, id);
        if (pedidos.existsByAutomovelId(id) || multas.existsByAutomovelId(id)) {
            carro.setAtivo(false);
            for (PedidoAluguel pedido : pedidos.findByAutomovelIdAndStatusIn(id,
                    EnumSet.of(StatusPedido.EM_ANALISE, StatusPedido.APROVADO))) {
                pedido.setStatus(StatusPedido.CANCELADO);
                pedido.setParecer("Carro retirado da frota");
                contratos.aoCancelar(pedido);
            }
            return Optional.of(resposta(automoveis.save(carro), logado));
        }
        // As fotos, os bloqueios e os lembretes têm chave estrangeira para o carro: saem antes dele
        // (multa não há: com multa o carro só é desativado, acima)
        fotos.apagarTodasDoCarro(id);
        bloqueios.apagarTodosDoCarro(id);
        lembretes.apagarTodosDoCarro(id);
        automoveis.delete(carro);
        return Optional.empty();
    }

    @Transactional
    public AutomovelLocadoraResponse reativar(UsuarioLogado logado, Long id) {
        Automovel carro = carroDaLocadora(logado, id);
        if (carro.isAtivo()) {
            throw new RegraNegocioException("Este carro já está ativo");
        }
        carro.setAtivo(true);
        return resposta(automoveis.save(carro), logado);
    }

    private Map<Long, Long> multasPendentesPorCarro(Long locadoraId) {
        return multas.contarPorCarro(locadoraId, SituacaoMulta.PENDENTE).stream()
                .collect(Collectors.toMap(MultaRepository.ContagemPorCarro::getAutomovelId,
                        MultaRepository.ContagemPorCarro::getQuantas));
    }

    // Id de outra locadora responde 404, igual a um id que não existe
    private Automovel carroDaLocadora(UsuarioLogado logado, Long id) {
        return automoveis.findByIdAndLocadoraId(id, logado.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Carro não encontrado"));
    }

    private AutomovelLocadoraResponse resposta(Automovel carro, UsuarioLogado logado) {
        return AutomovelLocadoraResponse.de(carro, midia.fotosDe(carro.getId(), logado.slug()),
                manutencao.vencendoPorCarro(logado.locadoraId()).getOrDefault(carro.getId(), 0L),
                multas.countByAutomovelIdAndSituacao(carro.getId(), SituacaoMulta.PENDENTE));
    }

    private AutomovelLocadoraResponse salvar(Automovel carro, UsuarioLogado logado) {
        try {
            return resposta(automoveis.saveAndFlush(carro), logado);
        } catch (DataIntegrityViolationException e) {
            // Dois cadastros simultâneos com a mesma placa ou frota: o banco barra o segundo
            String causa = String.valueOf(e.getMostSpecificCause().getMessage()).toLowerCase(Locale.ROOT);
            if (causa.contains("uk_automoveis_locadora_frota")) {
                throw new RegraNegocioException(FROTA_REPETIDA);
            }
            if (causa.contains("uk_automoveis_locadora_placa")) {
                throw new RegraNegocioException(PLACA_REPETIDA);
            }
            throw e;
        }
    }

    private static void copiar(AutomovelRequest dados, String placa, Automovel carro) {
        carro.setMarca(dados.marca().trim());
        carro.setModelo(dados.modelo().trim());
        carro.setAno(dados.ano());
        carro.setCor(dados.cor().trim());
        carro.setPlaca(placa);
        carro.setNumeroFrota(dados.numeroFrota());
        carro.setCategoria(dados.categoria());
        carro.setCambio(dados.cambio());
        carro.setLugares(dados.lugares());
        carro.setMalas(dados.malas());
        carro.setValorDiaria(dados.valorDiaria());
        Set<DocumentoExigido> documentos = EnumSet.noneOf(DocumentoExigido.class);
        if (dados.documentosExigidos() != null) {
            documentos.addAll(dados.documentosExigidos());
        }
        carro.setDocumentosExigidos(documentos);
        String observacao = dados.observacaoDocumentos();
        carro.setObservacaoDocumentos(observacao == null || observacao.isBlank() ? null : observacao.trim());
        carro.setCodigoFipe(textoOuNulo(dados.codigoFipe()));
        carro.setCombustivel(textoOuNulo(dados.combustivel()));
        carro.setCaucao(dados.caucao());
        carro.setItensIncluidos(itensLimpos(dados.itensIncluidos()));
        carro.setArCondicionado(Boolean.TRUE.equals(dados.arCondicionado()));
        carro.setAprovacaoPropria(Boolean.TRUE.equals(dados.aprovacaoPropria()));
    }

    // Tira os espaços das pontas, descarta os vazios e confere os limites
    private static List<String> itensLimpos(List<String> itens) {
        List<String> limpos = itens == null ? List.of()
                : itens.stream().filter(i -> i != null).map(String::trim).filter(i -> !i.isEmpty()).toList();
        if (limpos.size() > MAXIMO_ITENS) {
            throw new RegraNegocioException("Inclua no máximo " + MAXIMO_ITENS + " itens");
        }
        if (limpos.stream().anyMatch(i -> i.length() > MAXIMO_CARACTERES_ITEM)) {
            throw new RegraNegocioException("Cada item pode ter no máximo " + MAXIMO_CARACTERES_ITEM + " caracteres");
        }
        return new ArrayList<>(limpos);
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    // Maiúscula, sem espaços nem hífens: "abc-1d23" vira "ABC1D23"
    static String normalizarPlaca(String placa) {
        String normalizada = placa.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (normalizada.isEmpty()) {
            throw new RegraNegocioException("Informe a placa");
        }
        return normalizada;
    }

    private void validarAno(Integer ano) {
        int maximo = Year.now(relogio).getValue() + 1;
        if (ano < ANO_MINIMO || ano > maximo) {
            throw new RegraNegocioException("ano: Informe um ano entre " + ANO_MINIMO + " e " + maximo);
        }
    }
}

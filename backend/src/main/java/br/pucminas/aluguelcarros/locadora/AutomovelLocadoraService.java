package br.pucminas.aluguelcarros.locadora;

import java.time.Clock;
import java.time.Year;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.AcessoNegadoException;
import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

@Service
public class AutomovelLocadoraService {

    static final String PLACA_REPETIDA = "Já existe um carro com esta placa";
    static final String FROTA_REPETIDA = "Já existe um carro com este número de frota";
    private static final int ANO_MINIMO = 1990;

    private final AutomovelRepository automoveis;
    private final LocadoraRepository locadoras;
    private final PedidoRepository pedidos;
    private final Clock relogio;

    public AutomovelLocadoraService(AutomovelRepository automoveis, LocadoraRepository locadoras,
            PedidoRepository pedidos, Clock relogio) {
        this.automoveis = automoveis;
        this.locadoras = locadoras;
        this.pedidos = pedidos;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<AutomovelLocadoraResponse> listar(UsuarioLogado logado, int page, int size) {
        return automoveis.findByLocadoraId(logado.locadoraId(), pagina(page, size, Sort.by("numeroFrota")))
                .map(AutomovelLocadoraResponse::de);
    }

    // Página nunca negativa e tamanho entre 1 e 100
    static PageRequest pagina(int page, int size, Sort ordem) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), ordem);
    }

    @Transactional(readOnly = true)
    public AutomovelLocadoraResponse buscar(UsuarioLogado logado, Long id) {
        return AutomovelLocadoraResponse.de(carroDaLocadora(logado, id));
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
        return salvar(carro);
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
        return salvar(carro);
    }

    /** Vazio quando o carro foi excluído; com o carro (desativado) quando ele já teve pedidos. */
    @Transactional
    public Optional<AutomovelLocadoraResponse> excluir(UsuarioLogado logado, Long id) {
        Automovel carro = carroDaLocadora(logado, id);
        if (pedidos.existsByAutomovelId(id)) {
            carro.setAtivo(false);
            return Optional.of(AutomovelLocadoraResponse.de(automoveis.save(carro)));
        }
        automoveis.delete(carro);
        return Optional.empty();
    }

    // Id de outra locadora responde 404, igual a um id que não existe
    private Automovel carroDaLocadora(UsuarioLogado logado, Long id) {
        return automoveis.findByIdAndLocadoraId(id, logado.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Carro não encontrado"));
    }

    private AutomovelLocadoraResponse salvar(Automovel carro) {
        try {
            return AutomovelLocadoraResponse.de(automoveis.saveAndFlush(carro));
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

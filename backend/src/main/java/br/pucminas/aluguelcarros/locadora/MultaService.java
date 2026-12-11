package br.pucminas.aluguelcarros.locadora;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Multa;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.SituacaoMulta;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.repository.MultaRepository;
import br.pucminas.aluguelcarros.repository.PedidoRepository;
import br.pucminas.aluguelcarros.seguranca.UsuarioLogado;

/**
 * Multas do carro (dono e atendente). Na criação, o site acha o pedido em que o carro estava com um cliente na hora
 * da infração e grava. O cliente não vê as multas: a equipe avisa pelo WhatsApp.
 */
@Service
public class MultaService {

    private static final int DESCRICAO_MAXIMA = 120;
    private static final BigDecimal VALOR_MAXIMO = new BigDecimal("99999999.99");
    // Pedidos em que o carro saiu com o cliente
    private static final Set<StatusPedido> SAIRAM = EnumSet.of(StatusPedido.RETIRADO, StatusPedido.DEVOLVIDO);

    private final MultaRepository multas;
    private final AutomovelRepository automoveis;
    private final PedidoRepository pedidos;
    private final Clock relogio;

    public MultaService(MultaRepository multas, AutomovelRepository automoveis, PedidoRepository pedidos,
            Clock relogio) {
        this.multas = multas;
        this.automoveis = automoveis;
        this.pedidos = pedidos;
        this.relogio = relogio;
    }

    /** Da infração mais recente para a mais antiga. */
    @Transactional(readOnly = true)
    public List<MultaResponse> listar(UsuarioLogado logado, Long automovelId) {
        Automovel carro = carroDaLocadora(logado, automovelId);
        return multas.findByAutomovelIdOrderByDataInfracaoDescIdDesc(carro.getId()).stream()
                .map(MultaResponse::de).toList();
    }

    @Transactional
    public MultaResponse criar(UsuarioLogado logado, Long automovelId, MultaRequest dados) {
        Automovel carro = carroDaLocadora(logado, automovelId);
        LocalDateTime agora = LocalDateTime.now(relogio);
        String descricao = dados.descricao() == null ? "" : dados.descricao().trim();
        if (descricao.isEmpty() || descricao.length() > DESCRICAO_MAXIMA) {
            throw new RegraNegocioException("A descrição precisa ter de 1 a 120 caracteres");
        }
        if (dados.valor() == null || dados.valor().signum() <= 0) {
            throw new RegraNegocioException("O valor precisa ser maior que zero");
        }
        BigDecimal valor = dados.valor().setScale(2, RoundingMode.HALF_UP);
        if (valor.signum() <= 0) {
            throw new RegraNegocioException("O valor precisa ser maior que zero");
        }
        if (valor.compareTo(VALOR_MAXIMO) > 0) {
            throw new RegraNegocioException("O valor da multa pode ser no máximo R$ "
                    + new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")))
                            .format(VALOR_MAXIMO) + ".");
        }
        if (dados.dataInfracao().isAfter(agora)) {
            throw new RegraNegocioException("A data da infração não pode ser no futuro");
        }
        PedidoAluguel pedido = pedidos.pedidosNaHora(carro.getId(), SAIRAM, StatusPedido.RETIRADO,
                dados.dataInfracao(), agora).stream().findFirst().orElse(null);
        Multa multa = new Multa(carro, pedido, dados.dataInfracao(), descricao, valor, agora);
        return MultaResponse.de(multas.save(multa));
    }

    @Transactional
    public MultaResponse mudarSituacao(UsuarioLogado logado, Long automovelId, Long multaId, SituacaoMulta situacao) {
        Automovel carro = carroDaLocadora(logado, automovelId);
        Multa multa = multas.findByIdAndAutomovelId(multaId, carro.getId())
                .orElseThrow(() -> new NaoEncontradoException("Multa não encontrada"));
        multa.setSituacao(situacao);
        return MultaResponse.de(multa);
    }

    // Carro de outra locadora responde 404, igual a um id que não existe
    private Automovel carroDaLocadora(UsuarioLogado logado, Long id) {
        return automoveis.findByIdAndLocadoraId(id, logado.locadoraId())
                .orElseThrow(() -> new NaoEncontradoException("Carro não encontrado"));
    }
}

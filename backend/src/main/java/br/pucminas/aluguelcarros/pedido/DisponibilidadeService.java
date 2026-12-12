package br.pucminas.aluguelcarros.pedido;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Adicional;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.PedidoAdicional;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.regras.Preco;
import br.pucminas.aluguelcarros.regras.RegrasAluguel;
import br.pucminas.aluguelcarros.repository.AdicionalRepository;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.vitrine.VitrineService;

/**
 * Checagem de disponibilidade usada ao criar ou alterar um pedido (cliente e, depois, equipe).
 * Precisa rodar dentro da transação de quem chama: a trava na linha do carro só é solta no commit.
 */
@Service
public class DisponibilidadeService {

    static final String ADICIONAL_INDISPONIVEL = "Adicional indisponível";
    static final int MAXIMO_ADICIONAIS = 10;

    private final AutomovelRepository automoveis;
    private final AdicionalRepository adicionais;
    private final VitrineService vitrine;
    private final Clock relogio;

    public DisponibilidadeService(AutomovelRepository automoveis, AdicionalRepository adicionais,
            VitrineService vitrine, Clock relogio) {
        this.automoveis = automoveis;
        this.adicionais = adicionais;
        this.vitrine = vitrine;
        this.relogio = relogio;
    }

    /**
     * Trava o carro, confere se ele é da locadora e está ativo, valida as datas e o conflito
     * (ignorando o próprio pedido, se já existe) e congela no pedido o carro, as datas,
     * a diária atual do carro, a quantidade de diárias, o desconto por período (com a faixa), o retrato dos
     * adicionais escolhidos e o total. Na alteração sem mudar carro, datas nem a lista de adicionais, o preço
     * gravado fica como está; qualquer mudança é uma nova cotação, com os valores atuais.
     * idsAdicionais: os adicionais escolhidos (repetidos contam uma vez); cada um precisa estar ativo e ser da
     * locadora, senão 400 "Adicional indisponível". Nulo = manter os adicionais do pedido como estão (mesmo os
     * desativados depois): só o carro é cotado de novo (diária, desconto atual da locadora); os adicionais ficam com o
     * preço gravado e só o valor deles muda com o número novo de diárias (por dia), sem desconto sobre eles.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void reservar(PedidoAluguel pedido, Long locadoraId, Long automovelId, LocalDateTime retirada,
            LocalDateTime devolucao, Collection<Long> idsAdicionais) {
        boolean manter = idsAdicionais == null;
        if (!manter && idsAdicionais.size() > MAXIMO_ADICIONAIS) {
            throw new RegraNegocioException("Escolha no máximo " + MAXIMO_ADICIONAIS + " adicionais");
        }
        // A trava vem antes de ler as ocupações: um segundo pedido simultâneo espera aqui
        Automovel automovel = automoveis.travarPorId(automovelId)
                .filter(a -> a.getLocadora().getId().equals(locadoraId))
                .orElseThrow(() -> new NaoEncontradoException("Automóvel não encontrado"));
        if (!automovel.isAtivo()) {
            throw new RegraNegocioException("Este carro não está disponível para aluguel");
        }
        RegrasAluguel.validarRetiradaFutura(retirada, relogio);
        int diarias = RegrasAluguel.quantidadeDiarias(retirada, devolucao);

        Optional<LocalDate> conflito = RegrasAluguel.conflito(retirada, devolucao, vitrine.ocupacoesDo(automovel),
                pedido.getId());
        if (conflito.isPresent()) {
            throw new RegraNegocioException(RegrasAluguel.mensagemOcupado(conflito.get()));
        }

        // Pedido já existente com o mesmo carro, as mesmas datas e os mesmos adicionais (só a observação mudou):
        // mantém o preço gravado
        Set<Long> escolhidos = manter ? idsGravados(pedido) : new LinkedHashSet<>(idsAdicionais);
        boolean mesmaCotacao = pedido.getId() != null && automovel.getId().equals(pedido.getAutomovel().getId())
                && retirada.equals(pedido.getRetirada()) && devolucao.equals(pedido.getDevolucao())
                && escolhidos.equals(idsGravados(pedido));
        if (mesmaCotacao) {
            return;
        }
        List<Adicional> lista = manter ? List.of() : adicionaisEscolhidos(locadoraId, escolhidos);

        pedido.setAutomovel(automovel);
        pedido.setRetirada(retirada);
        pedido.setDevolucao(devolucao);
        pedido.setValorDiaria(automovel.getValorDiaria());
        pedido.setQuantidadeDiarias(diarias);
        // O mesmo cálculo da vitrine, com os descontos atuais da locadora e os adicionais; fica gravado no pedido
        Preco preco = RegrasAluguel.valorTotal(automovel.getValorDiaria(), diarias,
                automovel.getLocadora().getDescontoSemanaPct(), automovel.getLocadora().getDescontoMesPct(),
                manter ? pedido.getAdicionais().stream().map(PedidoAdicional::comoItem).toList()
                        : lista.stream().map(Adicional::comoItem).toList());
        RegrasAluguel.conferirLimiteDeValor(preco.subtotal(), preco.valorDesconto(), preco.valorAdicionais(),
                preco.total());
        pedido.setValorTotal(preco.total());
        pedido.setDescontoPct(preco.descontoPct());
        pedido.setValorDesconto(preco.valorDesconto());
        pedido.setFaixaDescontoDias(preco.faixaDescontoDias());
        pedido.setValorAdicionais(preco.valorAdicionais());
        if (manter) {
            pedido.getAdicionais().forEach(a -> a.recalcular(diarias));
        } else {
            pedido.trocarAdicionais(lista.stream()
                    .map(a -> new PedidoAdicional(pedido, a, RegrasAluguel.valorDoAdicional(a.comoItem(), diarias)))
                    .toList());
        }
    }

    // Os adicionais do retrato gravado (para saber se a escolha mudou na edição)
    private static Set<Long> idsGravados(PedidoAluguel pedido) {
        return pedido.getAdicionais().stream().map(PedidoAdicional::getAdicionalId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    // Na ordem em que a locadora mostra; um id inativo, de outra locadora ou que não existe dá 400
    private List<Adicional> adicionaisEscolhidos(Long locadoraId, Set<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        if (ids.stream().anyMatch(Objects::isNull)) {
            throw new RegraNegocioException(ADICIONAL_INDISPONIVEL);
        }
        Map<Long, Adicional> porId = adicionais.findByLocadoraIdAndAtivoTrueAndIdIn(locadoraId, ids).stream()
                .collect(Collectors.toMap(Adicional::getId, Function.identity()));
        if (!porId.keySet().containsAll(ids)) {
            throw new RegraNegocioException(ADICIONAL_INDISPONIVEL);
        }
        return porId.values().stream()
                .sorted(Comparator.comparingInt(Adicional::getOrdem).thenComparing(Adicional::getId))
                .toList();
    }
}

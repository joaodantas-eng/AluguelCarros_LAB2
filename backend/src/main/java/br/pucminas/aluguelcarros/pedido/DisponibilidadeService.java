package br.pucminas.aluguelcarros.pedido;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.exception.NaoEncontradoException;
import br.pucminas.aluguelcarros.exception.RegraNegocioException;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.regras.Preco;
import br.pucminas.aluguelcarros.regras.RegrasAluguel;
import br.pucminas.aluguelcarros.repository.AutomovelRepository;
import br.pucminas.aluguelcarros.vitrine.VitrineService;

/**
 * Checagem de disponibilidade usada ao criar ou alterar um pedido (cliente e, depois, equipe).
 * Precisa rodar dentro da transação de quem chama: a trava na linha do carro só é solta no commit.
 */
@Service
public class DisponibilidadeService {

    private final AutomovelRepository automoveis;
    private final VitrineService vitrine;
    private final Clock relogio;

    public DisponibilidadeService(AutomovelRepository automoveis, VitrineService vitrine, Clock relogio) {
        this.automoveis = automoveis;
        this.vitrine = vitrine;
        this.relogio = relogio;
    }

    /**
     * Trava o carro, confere se ele é da locadora e está ativo, valida as datas e o conflito
     * (ignorando o próprio pedido, se já existe) e congela no pedido o carro, as datas,
     * a diária atual do carro, a quantidade de diárias, o desconto por período (com a faixa) e o total.
     * Na alteração sem mudar carro nem datas, o preço gravado fica como está.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void reservar(PedidoAluguel pedido, Long locadoraId, Long automovelId, LocalDateTime retirada,
            LocalDateTime devolucao) {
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

        // Pedido já existente com o mesmo carro e as mesmas datas (só a observação mudou): mantém o preço gravado
        boolean mesmaCotacao = pedido.getId() != null && automovel.getId().equals(pedido.getAutomovel().getId())
                && retirada.equals(pedido.getRetirada()) && devolucao.equals(pedido.getDevolucao());
        if (mesmaCotacao) {
            return;
        }

        pedido.setAutomovel(automovel);
        pedido.setRetirada(retirada);
        pedido.setDevolucao(devolucao);
        pedido.setValorDiaria(automovel.getValorDiaria());
        pedido.setQuantidadeDiarias(diarias);
        // O mesmo cálculo da vitrine, com os descontos atuais da locadora; fica gravado no pedido
        Preco preco = RegrasAluguel.valorTotal(automovel.getValorDiaria(), diarias,
                automovel.getLocadora().getDescontoSemanaPct(), automovel.getLocadora().getDescontoMesPct());
        pedido.setValorTotal(preco.total());
        pedido.setDescontoPct(preco.descontoPct());
        pedido.setValorDesconto(preco.valorDesconto());
        pedido.setFaixaDescontoDias(preco.faixaDescontoDias());
    }
}

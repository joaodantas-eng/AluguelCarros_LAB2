package br.pucminas.aluguelcarros.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import br.pucminas.aluguelcarros.contrato.ResumoContrato;
import br.pucminas.aluguelcarros.contrato.SituacaoContrato;
import br.pucminas.aluguelcarros.model.Automovel;
import br.pucminas.aluguelcarros.model.Categoria;
import br.pucminas.aluguelcarros.model.Cliente;
import br.pucminas.aluguelcarros.model.DocumentoExigido;
import br.pucminas.aluguelcarros.model.NivelCombustivel;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.SituacaoCliente;
import br.pucminas.aluguelcarros.model.SituacaoPagamento;
import br.pucminas.aluguelcarros.model.StatusPedido;
import br.pucminas.aluguelcarros.regras.Extras;
import br.pucminas.aluguelcarros.regras.RegrasDoAluguel;

/**
 * Pedido como o front mostra. Os campos do cliente (nome, CPF, celular e situação) vão nulos
 * para o próprio cliente e preenchidos só para a equipe da locadora. O hash do contrato final
 * e o aviso de que o arquivo do cliente só conferiu pelo código também só vão para a equipe. A chave Pix
 * é o contrário: só vai para o cliente. As regras são as gravadas no pedido, para o comprovante. Os extras
 * (km excedente e atraso) foram calculados e gravados na devolução; totalGeral = valorTotal + valorExtras. O
 * pagamento dos extras (extrasPagos) é separado do pagamento do aluguel (situacaoPagamento). Os adicionais são o
 * retrato gravado no pedido; valorTotal = subtotal − desconto + valorAdicionais. documentosExigidos são os do carro
 * (lista vazia quando o carro não exige nenhum), para a equipe saber o que conferir antes de aprovar.
 */
public record PedidoResponse(Long id, Long automovelId, String automovelDescricao, Integer numeroFrota,
        Categoria categoria, LocalDateTime retirada, LocalDateTime devolucao, LocalDateTime devolucaoReal,
        Integer quantidadeDiarias, BigDecimal valorDiaria, BigDecimal valorTotal, int descontoPct,
        BigDecimal valorDesconto, Integer faixaDescontoDias, StatusPedido status,
        String observacao, String parecer, LocalDateTime criadoEm, String clienteNome, String clienteCpf,
        String clienteCelular, SituacaoCliente situacaoCliente, BigDecimal caucao,
        SituacaoContrato situacaoContrato, String codigoContrato, String hashContrato,
        boolean contratoConferidoPorCodigo, SituacaoPagamento situacaoPagamento, LocalDateTime pagoEm,
        String chavePix, RegrasDoAluguel regras, Integer kmRetirada, Integer kmDevolucao,
        NivelCombustivel combustivelRetirada, NivelCombustivel combustivelDevolucao, Integer kmExcedente,
        BigDecimal valorKmExtra, Integer horasAtraso, BigDecimal valorAtraso, BigDecimal valorExtras,
        BigDecimal totalGeral, boolean combustivelAbaixoDoCombinado, boolean extrasPagos,
        BigDecimal valorAdicionais, List<AdicionalDoPedidoResponse> adicionais,
        List<DocumentoExigido> documentosExigidos) {

    // Status em que o contrato faz parte do pedido
    private static final Set<StatusPedido> COM_CONTRATO =
            EnumSet.of(StatusPedido.APROVADO, StatusPedido.RETIRADO, StatusPedido.DEVOLVIDO);

    // Visão do próprio cliente: sem repetir os dados dele. contrato nulo = ainda não há linha na tabela
    public static PedidoResponse paraCliente(PedidoAluguel p, ResumoContrato contrato) {
        return montar(p, null, null, null, null, contrato, false);
    }

    // Visão da equipe da locadora: com nome, CPF, celular e situação do cliente e o hash final
    public static PedidoResponse paraEquipe(PedidoAluguel p, ResumoContrato contrato) {
        Cliente c = p.getCliente();
        if (c == null) {
            // Conta excluída: nome e CPF vêm da cópia guardada no contrato; celular e situação não existem mais
            return montar(p, contrato == null ? null : contrato.clienteNome() + " (conta excluída)",
                    contrato == null ? null : contrato.clienteCpf(), null, null, contrato, true);
        }
        return montar(p, c.getNome(), c.getCpf(), c.getCelular(), c.getSituacao(), contrato, true);
    }

    /**
     * Nula quando o pedido não está aprovado, retirado ou devolvido, ou quando não há contrato e a locadora
     * não exige. Um contrato que já existe aparece mesmo que a locadora tenha deixado de exigir.
     */
    public static SituacaoContrato situacaoContrato(PedidoAluguel p, ResumoContrato contrato) {
        if (!COM_CONTRATO.contains(p.getStatus())) {
            return null;
        }
        if (contrato != null) {
            return contrato.situacao();
        }
        return p.getLocadora().isExigirContrato() ? SituacaoContrato.AGUARDANDO_CLIENTE : null;
    }

    // A caução é lida do carro na hora da resposta
    private static PedidoResponse montar(PedidoAluguel p, String clienteNome, String clienteCpf,
            String clienteCelular, SituacaoCliente situacaoCliente, ResumoContrato contrato, boolean equipe) {
        Automovel a = p.getAutomovel();
        return new PedidoResponse(p.getId(), a.getId(), a.getMarca() + " " + a.getModelo(), a.getNumeroFrota(),
                a.getCategoria(), p.getRetirada(), p.getDevolucao(), p.getDevolucaoReal(), p.getQuantidadeDiarias(),
                p.getValorDiaria(), p.getValorTotal(), p.getDescontoPct(), p.getValorDesconto(),
                p.getFaixaDescontoDias(), p.getStatus(), p.getObservacao(), p.getParecer(),
                p.getCriadoEm(), clienteNome, clienteCpf, clienteCelular, situacaoCliente, a.getCaucao(),
                situacaoContrato(p, contrato), contrato == null ? null : contrato.codigo(),
                equipe && contrato != null ? contrato.hashFinal() : null,
                equipe && contrato != null && contrato.conferidoPorCodigo(),
                p.getSituacaoPagamento(), p.getPagoEm(), equipe ? null : chavePixPara(p),
                RegrasDoAluguel.doPedido(p), p.getKmRetirada(), p.getKmDevolucao(), p.getCombustivelRetirada(),
                p.getCombustivelDevolucao(), p.getKmExcedente(), p.getValorKmExtra(), p.getHorasAtraso(),
                p.getValorAtraso(), p.getValorExtras(), p.getValorTotal().add(p.getValorExtras()),
                Extras.combustivelAbaixo(p.getRegraCombustivel(), p.getCombustivelRetirada(),
                        p.getCombustivelDevolucao()),
                p.isExtrasPagos(), p.getValorAdicionais(),
                p.getAdicionais().stream().map(AdicionalDoPedidoResponse::de).toList(),
                a.getDocumentosExigidos().stream().sorted().toList());
    }

    /**
     * A chave Pix só vai para o cliente, e só se a locadora cadastrou uma: com o pedido aprovado e ainda não pago,
     * ou devolvido com extras que ainda não foram pagos.
     */
    private static String chavePixPara(PedidoAluguel p) {
        String chave = p.getLocadora().getChavePix();
        if (chave == null || chave.isBlank()) {
            return null;
        }
        boolean aluguelEmAberto = p.getStatus() == StatusPedido.APROVADO
                && p.getSituacaoPagamento() != SituacaoPagamento.PAGO;
        boolean extrasEmAberto = p.getStatus() == StatusPedido.DEVOLVIDO && p.getValorExtras().signum() > 0
                && !p.isExtrasPagos();
        return aluguelEmAberto || extrasEmAberto ? chave : null;
    }
}

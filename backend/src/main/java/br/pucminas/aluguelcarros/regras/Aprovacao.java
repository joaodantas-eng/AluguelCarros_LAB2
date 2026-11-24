package br.pucminas.aluguelcarros.regras;

import br.pucminas.aluguelcarros.model.ModoAprovacao;
import br.pucminas.aluguelcarros.model.SituacaoCliente;

/** Decide se um pedido novo já nasce aprovado, conforme o jeito de aprovar escolhido pela locadora. */
public final class Aprovacao {

    private Aprovacao() {
    }

    public static boolean saiAprovado(ModoAprovacao modo, SituacaoCliente situacao, boolean carroPedeAprovacaoPropria) {
        return switch (modo) {
            case POR_PEDIDO -> false;
            case POR_CLIENTE -> situacao == SituacaoCliente.APROVADO;
            case MISTO -> situacao == SituacaoCliente.APROVADO && !carroPedeAprovacaoPropria;
        };
    }
}

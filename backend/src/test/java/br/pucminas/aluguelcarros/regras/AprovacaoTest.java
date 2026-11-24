package br.pucminas.aluguelcarros.regras;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import br.pucminas.aluguelcarros.model.ModoAprovacao;
import br.pucminas.aluguelcarros.model.SituacaoCliente;

class AprovacaoTest {

    @Test
    void porPedidoNuncaSaiAprovado() {
        for (SituacaoCliente situacao : SituacaoCliente.values()) {
            assertThat(Aprovacao.saiAprovado(ModoAprovacao.POR_PEDIDO, situacao, false)).isFalse();
            assertThat(Aprovacao.saiAprovado(ModoAprovacao.POR_PEDIDO, situacao, true)).isFalse();
        }
    }

    @Test
    void porClienteSaiAprovadoSoComClienteAprovado() {
        assertThat(Aprovacao.saiAprovado(ModoAprovacao.POR_CLIENTE, SituacaoCliente.APROVADO, false)).isTrue();
        assertThat(Aprovacao.saiAprovado(ModoAprovacao.POR_CLIENTE, SituacaoCliente.APROVADO, true)).isTrue();
        assertThat(Aprovacao.saiAprovado(ModoAprovacao.POR_CLIENTE, SituacaoCliente.AGUARDANDO, false)).isFalse();
        assertThat(Aprovacao.saiAprovado(ModoAprovacao.POR_CLIENTE, SituacaoCliente.BLOQUEADO, false)).isFalse();
    }

    @Test
    void mistoRespeitaAAprovacaoPropriaDoCarro() {
        assertThat(Aprovacao.saiAprovado(ModoAprovacao.MISTO, SituacaoCliente.APROVADO, false)).isTrue();
        assertThat(Aprovacao.saiAprovado(ModoAprovacao.MISTO, SituacaoCliente.APROVADO, true)).isFalse();
        assertThat(Aprovacao.saiAprovado(ModoAprovacao.MISTO, SituacaoCliente.AGUARDANDO, false)).isFalse();
        assertThat(Aprovacao.saiAprovado(ModoAprovacao.MISTO, SituacaoCliente.BLOQUEADO, false)).isFalse();
    }
}

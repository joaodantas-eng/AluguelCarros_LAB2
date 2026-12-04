package br.pucminas.aluguelcarros.regras;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import br.pucminas.aluguelcarros.model.Locadora;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
import br.pucminas.aluguelcarros.model.RegraCombustivel;

class RegrasDoAluguelTest {

    private static final RegrasDoAluguel COMPLETAS = new RegrasDoAluguel(RegraCombustivel.MESMO_NIVEL, false, 200,
            new BigDecimal("0.80"), new BigDecimal("2000.00"), new BigDecimal("25.00"));

    @Test
    void frasesDaDecisao() {
        assertThat(COMPLETAS.frases()).containsExactly(
                "Devolva com o mesmo nível de combustível",
                "Até 200 km por dia; acima disso, R$ 0,80 por km",
                "Franquia do seguro: R$ 2.000,00",
                "Atraso: R$ 25,00 por hora");
    }

    @Test
    void tanqueCheioEKmLivre() {
        RegrasDoAluguel r = new RegrasDoAluguel(RegraCombustivel.TANQUE_CHEIO, true, null, null, null, null);
        assertThat(r.frases()).containsExactly("Devolva com o tanque cheio", "Quilometragem livre");
    }

    @Test
    void regraSemValorNaoAparece() {
        RegrasDoAluguel r = new RegrasDoAluguel(RegraCombustivel.SEM_REGRA, true, null, null, null, null);
        assertThat(r.frases()).containsExactly("Quilometragem livre");
        RegrasDoAluguel semCombustivel = new RegrasDoAluguel(null, true, null, null, null, null);
        assertThat(semCombustivel.frases()).containsExactly("Quilometragem livre");
    }

    @Test
    void camposDoContratoComValor() {
        assertThat(COMPLETAS.camposDoContrato())
            .containsEntry("regras.combustivel", "Devolva com o mesmo nível de combustível")
            .containsEntry("regras.km", "Até 200 km por dia; acima disso, R$ 0,80 por km")
            .containsEntry("regras.franquia", "Franquia do seguro: R$ 2.000,00")
            .containsEntry("regras.atraso", "Atraso: R$ 25,00 por hora")
            .hasSize(4);
    }

    @Test
    void camposDoContratoSemValorDizemQueNaoHaRegra() {
        RegrasDoAluguel r = new RegrasDoAluguel(RegraCombustivel.SEM_REGRA, true, null, null, null, null);
        assertThat(r.camposDoContrato())
            .containsEntry("regras.combustivel", "Sem regra de combustível")
            .containsEntry("regras.km", "Quilometragem livre")
            .containsEntry("regras.franquia", "Sem franquia do seguro")
            .containsEntry("regras.atraso", "Sem taxa por hora de atraso");
    }

    @Test
    void daLocadoraLeAsColunas() {
        Locadora l = new Locadora();
        assertThat(RegrasDoAluguel.daLocadora(l))
            .isEqualTo(new RegrasDoAluguel(RegraCombustivel.MESMO_NIVEL, true, null, null, null, null));
        l.setRegraCombustivel(RegraCombustivel.TANQUE_CHEIO);
        l.setKmLivre(false);
        l.setKmLimiteDia(150);
        l.setValorKmExcedente(new BigDecimal("1.20"));
        l.setFranquiaSeguro(new BigDecimal("1500.00"));
        l.setTaxaAtrasoHora(new BigDecimal("30.00"));
        assertThat(RegrasDoAluguel.daLocadora(l)).isEqualTo(new RegrasDoAluguel(RegraCombustivel.TANQUE_CHEIO, false,
                150, new BigDecimal("1.20"), new BigDecimal("1500.00"), new BigDecimal("30.00")));
    }

    @Test
    void retratoNoPedidoCopiaAsRegrasEPedidoAntigoNaoTemRegra() {
        Locadora l = new Locadora();
        l.setRegraCombustivel(RegraCombustivel.TANQUE_CHEIO);
        l.setKmLivre(false);
        l.setKmLimiteDia(150);
        l.setValorKmExcedente(new BigDecimal("1.20"));
        l.setTaxaAtrasoHora(new BigDecimal("30.00"));

        PedidoAluguel p = new PedidoAluguel();
        p.retratarRegrasDe(l);
        assertThat(p.getRegraCombustivel()).isEqualTo(RegraCombustivel.TANQUE_CHEIO);
        assertThat(p.getKmLimiteDia()).isEqualTo(150);
        assertThat(p.getValorKmExcedente()).isEqualByComparingTo("1.20");
        assertThat(p.getFranquiaSeguro()).isNull();
        assertThat(p.getTaxaAtrasoHora()).isEqualByComparingTo("30.00");
        assertThat(RegrasDoAluguel.doPedido(p)).isEqualTo(RegrasDoAluguel.daLocadora(l));

        // Pedido antigo: tudo nulo quer dizer "sem regra"
        RegrasDoAluguel antigo = RegrasDoAluguel.doPedido(new PedidoAluguel());
        assertThat(antigo.frases()).containsExactly("Quilometragem livre");
        assertThat(antigo.camposDoContrato()).containsEntry("regras.combustivel", "Sem regra de combustível");
    }

    @Test
    void retratoComKmLivreNaoGuardaLimite() {
        Locadora l = new Locadora();
        PedidoAluguel p = new PedidoAluguel();
        p.retratarRegrasDe(l);
        assertThat(p.getRegraCombustivel()).isEqualTo(RegraCombustivel.MESMO_NIVEL);
        assertThat(p.getKmLimiteDia()).isNull();
        assertThat(p.getValorKmExcedente()).isNull();
    }
}

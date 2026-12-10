package br.pucminas.aluguelcarros.regras;

import java.time.LocalDate;

/**
 * Quando um lembrete de manutenção aberto está "vencendo": a data limite a 15 dias ou menos de hoje (ou já
 * passada), ou o km atual do carro a 500 km ou menos do km limite (ou já passado). A mesma conta do front
 * (utils/manutencao.js).
 */
public final class VencimentoManutencao {

    public static final int DIAS_DE_AVISO = 15;
    public static final int KM_DE_AVISO = 500;

    private VencimentoManutencao() {
    }

    public static boolean vencendo(LocalDate dataLimite, Integer kmLimite, LocalDate hoje, Integer kmAtual) {
        boolean pelaData = dataLimite != null && !dataLimite.isAfter(hoje.plusDays(DIAS_DE_AVISO));
        boolean peloKm = kmLimite != null && kmAtual != null && kmAtual >= kmLimite - KM_DE_AVISO;
        return pelaData || peloKm;
    }

    /** O km atual do carro: o maior km de retirada ou de devolução entre os pedidos dele; nulo sem nenhum. */
    public static Integer kmAtual(Integer maiorRetirada, Integer maiorDevolucao) {
        if (maiorRetirada == null) {
            return maiorDevolucao;
        }
        return maiorDevolucao == null ? maiorRetirada : Math.max(maiorRetirada, maiorDevolucao);
    }
}

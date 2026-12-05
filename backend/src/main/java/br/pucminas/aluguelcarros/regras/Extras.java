package br.pucminas.aluguelcarros.regras;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

import br.pucminas.aluguelcarros.model.NivelCombustivel;
import br.pucminas.aluguelcarros.model.RegraCombustivel;

/**
 * O único cálculo dos extras da devolução, sempre com as regras gravadas no pedido (RegrasDoAluguel.doPedido).
 * Nulo quer dizer "não se calcula": sem limite de km (ou sem os dois km) não há km excedente; sem taxa de
 * atraso não há atraso. valorExtras é a soma do que foi calculado (0,00 quando nada). Dinheiro com 2 casas, HALF_UP.
 */
public record Extras(Integer kmExcedente, BigDecimal valorKmExtra, Integer horasAtraso, BigDecimal valorAtraso,
        BigDecimal valorExtras) {

    private static final long SEGUNDOS_DA_HORA = 3600;

    public static Extras calcular(RegrasDoAluguel regras, int diarias, Integer kmRetirada, Integer kmDevolucao,
            LocalDateTime devolucaoPrevista, LocalDateTime devolucaoReal) {
        Integer kmExcedente = null;
        BigDecimal valorKm = null;
        boolean comLimite = !regras.kmLivre() && regras.kmLimiteDia() != null && regras.valorKmExcedente() != null;
        if (comLimite && kmRetirada != null && kmDevolucao != null) {
            // km rodado − limite × diárias, nunca negativo
            long franquia = (long) regras.kmLimiteDia() * diarias;
            kmExcedente = (int) Math.max(0, (long) kmDevolucao - kmRetirada - franquia);
            valorKm = regras.valorKmExcedente().multiply(BigDecimal.valueOf(kmExcedente))
                    .setScale(2, RoundingMode.HALF_UP);
        }
        Integer horas = null;
        BigDecimal valorAtraso = null;
        if (regras.taxaAtrasoHora() != null) {
            horas = horasDeAtraso(devolucaoPrevista, devolucaoReal);
            valorAtraso = regras.taxaAtrasoHora().multiply(BigDecimal.valueOf(horas))
                    .setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        if (valorKm != null) {
            total = total.add(valorKm);
        }
        if (valorAtraso != null) {
            total = total.add(valorAtraso);
        }
        return new Extras(kmExcedente, valorKm, horas, valorAtraso, total);
    }

    // Horas entre a devolução prevista e a real, arredondadas para cima; 0 quando voltou na hora ou antes
    public static int horasDeAtraso(LocalDateTime prevista, LocalDateTime real) {
        if (!real.isAfter(prevista)) {
            return 0;
        }
        long segundos = Duration.between(prevista, real).toSeconds();
        return (int) ((segundos + SEGUNDOS_DA_HORA - 1) / SEGUNDOS_DA_HORA);
    }

    /**
     * "Combustível abaixo do combinado": o nível da devolução é menor que o exigido. Com MESMO_NIVEL, o exigido
     * é o nível da retirada; com TANQUE_CHEIO, é CHEIO. Sem regra, ou sem os níveis necessários, não avisa.
     */
    public static boolean combustivelAbaixo(RegraCombustivel regra, NivelCombustivel retirada,
            NivelCombustivel devolucao) {
        if (regra == null || devolucao == null) {
            return false;
        }
        NivelCombustivel exigido = switch (regra) {
            case MESMO_NIVEL -> retirada;
            case TANQUE_CHEIO -> NivelCombustivel.CHEIO;
            case SEM_REGRA -> null;
        };
        return exigido != null && devolucao.compareTo(exigido) < 0;
    }
}

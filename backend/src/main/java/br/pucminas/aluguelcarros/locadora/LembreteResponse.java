package br.pucminas.aluguelcarros.locadora;

import java.time.LocalDate;
import java.time.LocalDateTime;

import br.pucminas.aluguelcarros.model.LembreteManutencao;
import br.pucminas.aluguelcarros.model.TipoManutencao;
import br.pucminas.aluguelcarros.regras.VencimentoManutencao;

/** vencendo só vale para lembrete aberto (o concluído nunca está vencendo). */
public record LembreteResponse(Long id, TipoManutencao tipo, String descricao, LocalDate dataLimite, Integer kmLimite,
        LocalDateTime concluidoEm, boolean vencendo) {

    static LembreteResponse de(LembreteManutencao l, LocalDate hoje, Integer kmAtual) {
        boolean vencendo = l.getConcluidoEm() == null
                && VencimentoManutencao.vencendo(l.getDataLimite(), l.getKmLimite(), hoje, kmAtual);
        return new LembreteResponse(l.getId(), l.getTipo(), l.getDescricao(), l.getDataLimite(), l.getKmLimite(),
                l.getConcluidoEm(), vencendo);
    }
}

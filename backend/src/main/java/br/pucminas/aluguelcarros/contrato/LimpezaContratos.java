package br.pucminas.aluguelcarros.contrato;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.aluguelcarros.repository.PedidoRepository;

/**
 * Fim da guarda de 5 anos: apaga os contratos vencidos e, quando o cliente já excluiu a conta,
 * o pedido que só ficou por causa do contrato. Apaga também os contratos incompletos de pedidos
 * retirados, devolvidos ou cancelados (os PDFs têm endereço, CNH e RG e não servem de prova).
 */
@Component
public class LimpezaContratos {

    private final ContratoRepository contratos;
    private final PedidoRepository pedidos;
    private final Clock relogio;

    public LimpezaContratos(ContratoRepository contratos, PedidoRepository pedidos, Clock relogio) {
        this.contratos = contratos;
        this.pedidos = pedidos;
        this.relogio = relogio;
    }

    // Todo dia às 3h30 (horário de Brasília)
    @Scheduled(cron = "0 30 3 * * *", zone = "America/Sao_Paulo")
    @Transactional
    public void limpar() {
        LocalDate hoje = LocalDate.now(relogio);
        List<Long> orfaos = contratos.pedidosOrfaosVencidos(hoje);
        contratos.apagarVencidos(hoje);
        contratos.apagarDePedidosEncerrados(ContratoService.INCOMPLETOS, ContratoService.ENCERRADOS);
        pedidos.deleteAllByIdInBatch(orfaos);
    }
}

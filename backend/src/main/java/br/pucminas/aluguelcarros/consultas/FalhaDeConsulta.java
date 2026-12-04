package br.pucminas.aluguelcarros.consultas;

import org.slf4j.Logger;

/**
 * Registra em WARN a falha de uma consulta externa (FIPE, CEP, CNPJ): só o serviço e o status.
 * Nunca o CEP, o CNPJ, a URL ou a mensagem da exceção (que trazem o valor consultado).
 */
final class FalhaDeConsulta {

    private static final String FORMATO = "Consulta externa falhou: servico={} status={}";

    private FalhaDeConsulta() {
    }

    static void registrar(Logger log, String servico, int status) {
        log.warn(FORMATO, servico, status);
    }

    static void registrar(Logger log, String servico, String situacao) {
        log.warn(FORMATO, servico, situacao);
    }

    // Sem resposta HTTP (timeout, conexão recusada): só o tipo do erro, sem a mensagem
    static void registrar(Logger log, String servico, Exception erro) {
        log.warn(FORMATO, servico, "sem resposta (" + erro.getClass().getSimpleName() + ")");
    }
}

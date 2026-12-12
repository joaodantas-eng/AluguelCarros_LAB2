package br.pucminas.aluguelcarros.comum;

import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;

/** Reconhece qual restrição do banco (índice único, chave estrangeira...) uma gravação violou. */
public final class Restricoes {

    private Restricoes() {
    }

    /**
     * Diz se a violação veio da restrição com este nome (sem diferenciar maiúsculas). Procura em toda a
     * cadeia de causas, porque cada banco coloca o nome numa camada diferente da mensagem.
     */
    public static boolean violou(DataIntegrityViolationException e, String nome) {
        String procurado = nome.toLowerCase(Locale.ROOT);
        for (Throwable causa = e; causa != null; causa = causa.getCause() == causa ? null : causa.getCause()) {
            String texto = causa.getMessage();
            if (texto != null && texto.toLowerCase(Locale.ROOT).contains(procurado)) {
                return true;
            }
        }
        return false;
    }
}

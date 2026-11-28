package br.pucminas.aluguelcarros.exception;

/** Duas pessoas mexeram no mesmo registro ao mesmo tempo: vira 409 com uma mensagem para tentar de novo. */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}

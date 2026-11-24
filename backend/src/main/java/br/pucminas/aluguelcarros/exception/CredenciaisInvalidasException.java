package br.pucminas.aluguelcarros.exception;

// Login recusado (usuário inexistente, senha errada ou locadora inativa). Vira resposta HTTP 401.
public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException(String mensagem) {
        super(mensagem);
    }
}

package br.pucminas.aluguelcarros.exception;

// Quando o usuário está logado mas o perfil dele não pode fazer a ação (ex.: atendente mudando a diária). Vira HTTP 403.
public class AcessoNegadoException extends RuntimeException {

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}

package br.pucminas.aluguelcarros.exception;

/** Login bloqueado por excesso de tentativas erradas. Vira resposta HTTP 429. */
public class MuitasTentativasException extends RuntimeException {

    public static final String MENSAGEM = "Muitas tentativas. Espere 15 minutos e tente de novo.";

    public MuitasTentativasException() {
        super(MENSAGEM);
    }

    public MuitasTentativasException(String mensagem) {
        super(mensagem);
    }
}

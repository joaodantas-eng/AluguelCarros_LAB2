package br.pucminas.aluguelcarros.exception;

/** API externa (FIPE, BrasilAPI) fora do ar, lenta ou com limite estourado. */
public class ServicoExternoIndisponivelException extends RuntimeException {

    public static final String MENSAGEM = "A consulta automática está indisponível agora. Preencha os dados à mão.";

    public ServicoExternoIndisponivelException(Throwable causa) {
        super(MENSAGEM, causa);
    }
}

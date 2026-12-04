package br.pucminas.aluguelcarros.regras;

import java.security.SecureRandom;

/**
 * Senha provisória que a equipe gera para o cliente que esqueceu a dele: 8 caracteres sorteados
 * com SecureRandom, sem letras e números que se confundem (I, l, O, 0, 1, o).
 * Nunca vai para log: aparece uma única vez, na resposta para a equipe.
 */
public final class SenhaProvisoria {

    public static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    public static final int TAMANHO = 8;

    private static final SecureRandom SORTEIO = new SecureRandom();

    private SenhaProvisoria() {
    }

    public static String gerar() {
        StringBuilder senha = new StringBuilder(TAMANHO);
        for (int i = 0; i < TAMANHO; i++) {
            senha.append(ALFABETO.charAt(SORTEIO.nextInt(ALFABETO.length())));
        }
        return senha.toString();
    }
}

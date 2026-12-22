package br.pucminas.aluguelcarros.regras;

import java.util.Locale;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;

/**
 * CNPJ guardado sem pontuação, em maiúsculas. Aceita o formato novo (desde julho de 2026): as 12 primeiras posições
 * podem ter letras; os dois dígitos verificadores continuam sendo números.
 */
public final class Cnpj {

    public static final String MENSAGEM_INVALIDO = "Confira o CNPJ: ele não é um CNPJ válido.";

    private Cnpj() {
    }

    public static String exigirValido(String cnpj) {
        String limpo = cnpj == null ? "" : cnpj.replaceAll("[.\\-/\\s]", "").toUpperCase(Locale.ROOT);
        if (!limpo.matches("[0-9A-Z]{12}[0-9]{2}") || limpo.chars().distinct().count() == 1
                || digitoVerificador(limpo, 12) != limpo.charAt(12) - '0'
                || digitoVerificador(limpo, 13) != limpo.charAt(13) - '0') {
            throw new RegraNegocioException(MENSAGEM_INVALIDO);
        }
        return limpo;
    }

    // Módulo 11 com pesos de 2 a 9, da direita para a esquerda. O valor de cada caractere é o código ASCII menos 48
    // (0 a 9 valem eles mesmos; A vale 17), regra da Receita para o CNPJ com letras.
    private static int digitoVerificador(String cnpj, int quantos) {
        int soma = 0;
        int peso = 2;
        for (int i = quantos - 1; i >= 0; i--) {
            soma += (cnpj.charAt(i) - '0') * peso;
            peso = peso == 9 ? 2 : peso + 1;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}

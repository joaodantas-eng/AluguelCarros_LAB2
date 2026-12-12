package br.pucminas.aluguelcarros.regras;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;

// CPF é guardado e comparado só com os 11 dígitos (sem pontos e traço).
public final class Cpf {

    private Cpf() {
    }

    public static String normalizar(String cpf) {
        String digitos = cpf == null ? "" : cpf.replaceAll("\\D", "");
        if (digitos.length() != 11) {
            throw new RegraNegocioException("CPF inválido");
        }
        return digitos;
    }

    public static final String MENSAGEM_INVALIDO = "Confira o CPF: os números não formam um CPF válido.";

    /** Os 11 dígitos formam um CPF de verdade: dois dígitos verificadores certos e não todos iguais. */
    public static boolean valido(String cpf) {
        String digitos = cpf == null ? "" : cpf.replaceAll("\\D", "");
        if (digitos.length() != 11 || digitos.chars().distinct().count() == 1) {
            return false;
        }
        return digitoVerificador(digitos, 9) == digitos.charAt(9) - '0'
                && digitoVerificador(digitos, 10) == digitos.charAt(10) - '0';
    }

    /** Só os dígitos de um CPF válido; senão 400 com a mensagem de conferir o CPF (usado no cadastro). */
    public static String exigirValido(String cpf) {
        if (!valido(cpf)) {
            throw new RegraNegocioException(MENSAGEM_INVALIDO);
        }
        return cpf.replaceAll("\\D", "");
    }

    // Dígito verificador dos primeiros "quantos" dígitos: pesos de quantos + 1 até 2, resto da soma × 10 por 11
    private static int digitoVerificador(String digitos, int quantos) {
        int soma = 0;
        for (int i = 0; i < quantos; i++) {
            soma += (digitos.charAt(i) - '0') * (quantos + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }
}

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
}

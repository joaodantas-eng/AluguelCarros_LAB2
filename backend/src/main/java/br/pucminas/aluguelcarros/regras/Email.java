package br.pucminas.aluguelcarros.regras;

import java.util.Locale;
import java.util.regex.Pattern;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;

/** E-mail de quem usa a área da equipe: guardado sem espaços em volta e em minúsculas. */
public final class Email {

    // Algo@algo.algo, sem espaço (a confirmação de verdade é a pessoa conseguir entrar)
    private static final Pattern FORMATO = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private Email() {
    }

    public static String exigirValido(String informado) {
        String email = informado.trim().toLowerCase(Locale.ROOT);
        if (!FORMATO.matcher(email).matches()) {
            throw new RegraNegocioException("E-mail inválido");
        }
        return email;
    }
}

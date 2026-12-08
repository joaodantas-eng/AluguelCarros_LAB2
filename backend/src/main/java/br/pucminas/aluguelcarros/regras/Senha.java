package br.pucminas.aluguelcarros.regras;

import java.nio.charset.StandardCharsets;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;

/** Regras da senha escolhida pelo usuário (cadastro e troca). */
public final class Senha {

    public static final int MINIMO = 6;

    // O BCrypt só usa os primeiros 72 bytes (e o Spring recusa senha maior). Acento ocupa 2 bytes em UTF-8.
    public static final int MAXIMO_DE_BYTES = 72;

    public static final String IGUAL_A_ATUAL = "A senha nova precisa ser diferente da atual";

    private Senha() {
    }

    public static void conferirNova(String senha) {
        if (senha.length() < MINIMO) {
            throw new RegraNegocioException("A senha precisa ter pelo menos 6 caracteres");
        }
        if (senha.getBytes(StandardCharsets.UTF_8).length > MAXIMO_DE_BYTES) {
            throw new RegraNegocioException("A senha pode ter no máximo 72 caracteres");
        }
    }
}

package br.pucminas.aluguelcarros.publicacao;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * A hospedagem entrega o banco num endereço só (DATABASE_URL=postgres://usuario:senha@servidor:5432/banco). O Java usa
 * outro formato e a senha à parte: aqui ele vira as três variáveis que o application.properties lê. Quem definir as
 * SUPABASE_DB_* continua mandando, porque isto entra só como valor padrão.
 */
public final class BancoDaHospedagem {

    private BancoDaHospedagem() {
    }

    public static Map<String, Object> variaveis(String databaseUrl) {
        if (databaseUrl == null || databaseUrl.isBlank()) {
            return Map.of();
        }
        URI uri;
        try {
            uri = URI.create(databaseUrl.trim());
        } catch (IllegalArgumentException e) {
            throw invalida(); // sem a causa: a mensagem dela traz o endereço inteiro, com a senha
        }
        String credenciais = uri.getRawUserInfo();
        boolean postgres = "postgres".equals(uri.getScheme()) || "postgresql".equals(uri.getScheme());
        if (!postgres || uri.getHost() == null || credenciais == null || !credenciais.contains(":")) {
            throw invalida();
        }
        int doisPontos = credenciais.indexOf(':');
        String porta = uri.getPort() == -1 ? "" : ":" + uri.getPort();
        String opcoes = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
        return Map.of(
                "SUPABASE_DB_URL", "jdbc:postgresql://" + uri.getHost() + porta + uri.getRawPath() + opcoes,
                "SUPABASE_DB_USER", decodificar(credenciais.substring(0, doisPontos)),
                "SUPABASE_DB_PASSWORD", decodificar(credenciais.substring(doisPontos + 1)));
    }

    // Só o %xx: na senha, o "+" é um "+" mesmo
    private static String decodificar(String texto) {
        return URLDecoder.decode(texto.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    private static IllegalStateException invalida() {
        return new IllegalStateException(
                "DATABASE_URL inválida: use postgres://usuario:senha@servidor:5432/banco");
    }
}

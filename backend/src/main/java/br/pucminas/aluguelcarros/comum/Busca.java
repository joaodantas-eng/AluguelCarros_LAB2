package br.pucminas.aluguelcarros.comum;

import java.util.Locale;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;

/** Pedaços da busca por texto das telas da equipe (nome, CPF e celular), feita no banco. */
public final class Busca {

    private Busca() {
    }

    /** Nada além de dígitos e da pontuação de CPF e telefone: a busca é por número, não por nome. */
    public static boolean pareceNumero(String texto) {
        return texto.matches("[\\d.\\-()+/\\s]+") && texto.chars().anyMatch(Character::isDigit);
    }

    public static String soDigitos(String texto) {
        return texto.replaceAll("\\D", "");
    }

    /** Celular colado com o código do Brasil ("+55 31 98888-7777"): o banco guarda sem o 55. */
    public static String semCodigoDoPais(String digitos) {
        return (digitos.length() == 12 || digitos.length() == 13) && digitos.startsWith("55") ? digitos.substring(2) : digitos;
    }

    /** O nome contém o texto, sem diferenciar maiúsculas e minúsculas. */
    public static Predicate nomeContem(CriteriaBuilder cb, Expression<String> nome, String texto) {
        return cb.like(cb.lower(nome), "%" + escapar(texto.toLowerCase(Locale.ROOT)) + "%", '\\');
    }

    /** O campo (só dígitos no banco) começa com os dígitos digitados. */
    public static Predicate comecaCom(CriteriaBuilder cb, Expression<String> campo, String digitos) {
        return cb.like(campo, escapar(digitos) + "%", '\\');
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}

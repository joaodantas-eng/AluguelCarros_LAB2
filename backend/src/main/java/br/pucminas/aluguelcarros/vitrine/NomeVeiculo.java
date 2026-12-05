package br.pucminas.aluguelcarros.vitrine;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Nomes enxutos para a vitrine: "GM - Chevrolet" vira "Chevrolet" e "ONIX HATCH 1.0 12V Flex" vira "Onix". */
public final class NomeVeiculo {

    private static final String SEPARADOR = " - ";
    private static final Set<String> CARROCERIAS = Set.of("HATCH", "SEDAN", "SEDÃ");

    private NomeVeiculo() {
    }

    public static String marca(String bruta) {
        String nome = bruta.trim();
        int separador = nome.lastIndexOf(SEPARADOR);
        if (separador >= 0) {
            nome = nome.substring(separador + SEPARADOR.length()).trim();
        }
        return capitalizarGritos(nome.split("\\s+"));
    }

    public static String modelo(String bruto) {
        String[] palavras = bruto.trim().split("\\s+");
        List<String> resultado = new ArrayList<>();
        resultado.add(palavras[0]);
        for (int i = 1; i < palavras.length; i++) {
            String palavra = palavras[i];
            if (temDigito(palavra) || palavra.endsWith(".")) {
                break;
            }
            if (CARROCERIAS.contains(palavra.toUpperCase(Locale.ROOT))) {
                continue;
            }
            resultado.add(palavra);
        }
        return capitalizarGritos(resultado.toArray(String[]::new));
    }

    // Palavra toda em maiúsculas, sem dígito e com mais de 3 letras vira "Capitalizada" (BMW, GM e HB20 ficam)
    private static String capitalizarGritos(String[] palavras) {
        List<String> saida = new ArrayList<>();
        for (String palavra : palavras) {
            boolean grito = palavra.length() > 3 && !temDigito(palavra) && palavra.equals(palavra.toUpperCase(Locale.ROOT));
            saida.add(grito ? palavra.charAt(0) + palavra.substring(1).toLowerCase(Locale.ROOT) : palavra);
        }
        return String.join(" ", saida);
    }

    private static boolean temDigito(String palavra) {
        return palavra.chars().anyMatch(Character::isDigit);
    }
}

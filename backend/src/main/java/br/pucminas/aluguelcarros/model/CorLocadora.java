package br.pucminas.aluguelcarros.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * As cores que a locadora pode escolher para a vitrine. Cada uma já traz o conjunto completo
 * (cor da marca, versão escura, fundo suave e cor do texto sobre a marca), todas com contraste
 * de pelo menos 4,5:1 do texto branco e do onBrand2 sobre a cor da marca ("Branco Garantido").
 */
public enum CorLocadora {
    AZUL("Azul", "#1A5FD0", "#154DAA", "#DCE8FD", "#E3ECFF"),
    VERMELHO("Vermelho", "#C8102E", "#9E0C24", "#FADDE2", "#FFE6EA"),
    PETROLEO("Petróleo", "#0F5E66", "#0A474D", "#D6ECEE", "#DDF0F2"),
    VERDE("Verde", "#1B7A3E", "#14602F", "#D8EFE0", "#E0F3E6"),
    ROXO("Roxo", "#6B3FC4", "#5530A0", "#E7DDFA", "#EDE5FB"),
    GRAFITE("Grafite", "#3A4350", "#2A313B", "#E0E4EA", "#E8EBF0");

    private final String nome;
    private final String brand;
    private final String brandDeep;
    private final String brandSoft;
    private final String onBrand2;

    CorLocadora(String nome, String brand, String brandDeep, String brandSoft, String onBrand2) {
        this.nome = nome;
        this.brand = brand;
        this.brandDeep = brandDeep;
        this.brandSoft = brandSoft;
        this.onBrand2 = onBrand2;
    }

    /** Nome para exibir na tela. */
    public String nome() { return nome; }
    public String brand() { return brand; }
    public String brandDeep() { return brandDeep; }
    public String brandSoft() { return brandSoft; }
    public String onBrand2() { return onBrand2; }

    /** Acha a cor pelo hex da marca, sem diferenciar maiúsculas de minúsculas. */
    public static Optional<CorLocadora> porHex(String hex) {
        if (hex == null) {
            return Optional.empty();
        }
        return Arrays.stream(values()).filter(c -> c.brand.equalsIgnoreCase(hex.trim())).findFirst();
    }

    public static CorLocadora padrao() {
        return AZUL;
    }
}

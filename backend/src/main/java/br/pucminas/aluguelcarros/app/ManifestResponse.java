package br.pucminas.aluguelcarros.app;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Web App Manifest: o que o celular usa para instalar a página como app (nome, ícones, cor). */
public record ManifestResponse(
        String name,
        @JsonProperty("short_name") String shortName,
        @JsonProperty("start_url") String startUrl,
        String scope,
        String display,
        @JsonProperty("theme_color") String themeColor,
        @JsonProperty("background_color") String backgroundColor,
        List<Icone> icons) {

    static final int LIMITE_DO_NOME_CURTO = 12;

    public record Icone(String src, String sizes, String type) {
    }

    /** Manifest de app em tela cheia, fundo branco, com os ícones 192 e 512 em {prefixo}/icone-{tamanho}.png. */
    static ManifestResponse de(String nome, String endereco, String cor, String prefixoDosIcones) {
        String limpo = nome.strip();
        String curto = limpo.length() > LIMITE_DO_NOME_CURTO ? limpo.substring(0, LIMITE_DO_NOME_CURTO).strip() : limpo;
        return new ManifestResponse(limpo, curto, endereco, endereco, "standalone", cor, "#ffffff",
                List.of(icone(prefixoDosIcones, GeradorDeIcone.PEQUENO), icone(prefixoDosIcones, GeradorDeIcone.GRANDE)));
    }

    private static Icone icone(String prefixo, int tamanho) {
        return new Icone(prefixo + "/icone-" + tamanho + ".png", tamanho + "x" + tamanho, "image/png");
    }
}

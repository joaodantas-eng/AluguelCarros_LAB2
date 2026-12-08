package br.pucminas.aluguelcarros.contrato;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.pucminas.aluguelcarros.exception.RegraNegocioException;

/** Texto do contrato de locação: os campos que o site preenche, a validação e o contrato padrão. */
public final class ModeloContrato {

    public static final List<String> CAMPOS = List.of(
            "locadora.nome", "locadora.cnpj", "locadora.endereco", "locadora.regras",
            "carro.marca", "carro.modelo", "carro.ano", "carro.cor", "carro.placa", "carro.numeroFrota",
            "pedido.numero", "pedido.retirada", "pedido.devolucao", "pedido.diarias", "pedido.valorDiaria",
            "pedido.subtotal", "pedido.desconto", "pedido.total", "pedido.caucao", "pedido.itensIncluidos",
            "pedido.adicionais", "regras.combustivel", "regras.km", "regras.franquia", "regras.atraso",
            "cliente.nome", "cliente.cpf", "cliente.endereco", "cliente.cnh", "cliente.rg",
            "contrato.codigo", "contrato.data");

    static final int LIMITE = 50000;
    static final String SEM_VALOR = "não se aplica";

    private static final Pattern CAMPO = Pattern.compile("\\{([^{}]*)}");
    private static final String ARQUIVO_PADRAO = "contrato/contrato-padrao.txt";

    private ModeloContrato() {
    }

    /** O contrato padrão do site, lido do classpath. */
    public static String padrao() {
        try (InputStream in = ModeloContrato.class.getClassLoader().getResourceAsStream(ARQUIVO_PADRAO)) {
            if (in == null) {
                throw new IllegalStateException("Contrato padrão não encontrado: " + ARQUIVO_PADRAO);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** O texto é o padrão do site? Ignora fim de linha (CRLF) e espaços ou linhas em branco no fim. */
    public static boolean igualAoPadrao(String texto) {
        return texto != null && normalizar(texto).equals(normalizar(padrao()));
    }

    private static String normalizar(String texto) {
        return texto.replace("\r\n", "\n").replace('\r', '\n').stripTrailing();
    }

    /** Recusa texto vazio, grande demais ou com algum {campo} que o site não conhece. */
    public static void validar(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new RegraNegocioException("Escreva o texto do contrato");
        }
        if (texto.length() > LIMITE) {
            throw new RegraNegocioException("O contrato pode ter no máximo " + LIMITE + " caracteres");
        }
        Matcher m = CAMPO.matcher(texto);
        while (m.find()) {
            if (!CAMPOS.contains(m.group(1))) {
                throw new RegraNegocioException("Campo desconhecido no contrato: {" + m.group(1) + "}");
            }
        }
    }

    /** Troca cada {campo} pelo valor; valor nulo ou em branco vira "não se aplica". */
    public static String preencher(String texto, Map<String, String> valores) {
        return CAMPO.matcher(texto).replaceAll(m -> {
            String valor = valores.get(m.group(1));
            return Matcher.quoteReplacement(valor == null || valor.isBlank() ? SEM_VALOR : valor);
        });
    }
}

package br.pucminas.aluguelcarros.cliente;

import jakarta.validation.constraints.NotBlank;

/** Dados que o cliente pode mudar. senhaNova é opcional (vazia = mantém a senha atual). */
public record PerfilRequest(
        @NotBlank(message = "Informe o nome") String nome,
        @NotBlank(message = "Informe o celular") String celular,
        String senhaNova) {
}

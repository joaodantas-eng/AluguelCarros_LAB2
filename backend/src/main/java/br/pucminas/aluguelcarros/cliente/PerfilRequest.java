package br.pucminas.aluguelcarros.cliente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados que o cliente pode mudar. senhaNova é opcional (vazia = mantém a senha atual). */
public record PerfilRequest(
        @NotBlank(message = "Informe o nome") @Size(max = 255, message = "O nome pode ter no máximo 255 caracteres") String nome,
        @NotBlank(message = "Informe o celular") String celular,
        @Size(max = 72, message = "A senha pode ter no máximo 72 caracteres") String senhaNova) {
}

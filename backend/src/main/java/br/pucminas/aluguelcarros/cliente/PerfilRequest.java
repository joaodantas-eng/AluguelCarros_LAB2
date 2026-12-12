package br.pucminas.aluguelcarros.cliente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados que o cliente pode mudar. senhaNova é opcional (vazia = mantém a senha atual); com senha nova,
 * senhaAtual é obrigatória. O tamanho da senha nova (mínimo e máximo de 72 bytes) é conferido no serviço (regras/Senha).
 */
public record PerfilRequest(
        @NotBlank(message = "Informe o nome") @Size(max = 255, message = "O nome pode ter no máximo 255 caracteres") String nome,
        @NotBlank(message = "Informe o celular") String celular,
        String senhaAtual,
        String senhaNova) {
}

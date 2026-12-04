package br.pucminas.aluguelcarros.locadora;

import jakarta.validation.constraints.NotBlank;

/** A troca da própria senha: pede a atual. O tamanho da nova (6 a 72 bytes) é conferido no serviço (regras/Senha). */
public record TrocaSenhaRequest(
        @NotBlank(message = "Informe a senha atual") String senhaAtual,
        @NotBlank(message = "Informe a senha nova") String senhaNova) {

    // A senha não vai para log
    @Override
    public String toString() {
        return "TrocaSenhaRequest[senhas=ocultas]";
    }
}

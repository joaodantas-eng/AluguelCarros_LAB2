package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.PapelFuncionario;

/** Os dados de quem está logado na tela Minha conta (nunca leva a senha). */
public record ContaResponse(String nome, String email, PapelFuncionario papel) {

    static ContaResponse de(Funcionario f) {
        return new ContaResponse(f.getNome(), f.getEmail(), f.getPapel());
    }
}

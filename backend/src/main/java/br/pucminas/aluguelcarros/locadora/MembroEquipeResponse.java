package br.pucminas.aluguelcarros.locadora;

import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.PapelFuncionario;

/** Uma pessoa da equipe na tela Equipe (nunca leva a senha). */
public record MembroEquipeResponse(Long id, String nome, String email, PapelFuncionario papel, boolean ativo) {

    static MembroEquipeResponse de(Funcionario f) {
        return new MembroEquipeResponse(f.getId(), f.getNome(), f.getEmail(), f.getPapel(), f.isAtivo());
    }
}

package br.pucminas.aluguelcarros.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/** Funcionário de uma locadora (dono ou atendente). O login é o e-mail, único na plataforma. */
@Entity
@Table(name = "funcionarios")
public class Funcionario extends Usuario {

    @Column(nullable = false, unique = true)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PapelFuncionario papel;

    // Desativado não entra (o dono desativa e reativa atendentes; o dono não pode ser desativado)
    @Column(nullable = false)
    private boolean ativo = true;

    // O perfil do funcionário é o seu papel: "DONO" ou "ATENDENTE"
    @Override
    public String getPerfil() {
        return papel.name();
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public PapelFuncionario getPapel() { return papel; }
    public void setPapel(PapelFuncionario papel) { this.papel = papel; }

    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}

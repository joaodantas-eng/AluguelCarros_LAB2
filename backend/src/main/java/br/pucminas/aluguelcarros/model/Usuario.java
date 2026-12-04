package br.pucminas.aluguelcarros.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Classe base de todos os usuários do sistema (Cliente e Funcionario).
 * Guarda só o que é comum: nome, senha e a locadora a que pertence.
 *
 * InheritanceType.JOINED: cria a tabela "usuarios" e uma tabela para cada filha
 * ("clientes" e "funcionarios"), ligadas pelo mesmo id.
 */
@Entity
@Table(name = "usuarios")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    // A senha é salva criptografada (BCrypt), nunca em texto puro
    @Column(nullable = false)
    private String senha;

    // Hora da última troca de senha (nulo = nunca trocou). Token emitido antes dela não vale.
    @Column(name = "senha_alterada_em")
    private LocalDateTime senhaAlteradaEm;

    // Todo usuário pertence a uma locadora
    @ManyToOne(optional = false)
    @JoinColumn(name = "locadora_id")
    private Locadora locadora;

    // Perfil que vai no token: "CLIENTE", "DONO" ou "ATENDENTE"
    public abstract String getPerfil();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }

    public LocalDateTime getSenhaAlteradaEm() { return senhaAlteradaEm; }

    /** Grava a senha nova (já criptografada) e a hora da troca, que derruba os tokens antigos. */
    public void trocarSenha(String senhaCriptografada, LocalDateTime agora) {
        this.senha = senhaCriptografada;
        this.senhaAlteradaEm = agora;
    }

    /** Derruba os tokens já emitidos sem trocar a senha (ex.: atendente desativado). */
    public void encerrarSessoes(LocalDateTime agora) {
        this.senhaAlteradaEm = agora;
    }

    public Locadora getLocadora() { return locadora; }
    public void setLocadora(Locadora locadora) { this.locadora = locadora; }
}

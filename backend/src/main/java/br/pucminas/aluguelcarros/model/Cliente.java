package br.pucminas.aluguelcarros.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * Cliente de uma locadora. Só guarda o mínimo: nome, CPF, celular e senha.
 * O CPF é o login e é único dentro da locadora (o mesmo CPF pode existir em outra).
 * O sistema nunca guarda documentos nem números de documentos do cliente.
 */
@Entity
@Table(name = "clientes")
public class Cliente extends Usuario {

    // Cópia de usuarios.locadora_id, para o banco garantir UNIQUE (locadora_id, cpf)
    @Column(name = "locadora_id", nullable = false, updatable = false)
    private Long locadoraId;

    // 11 dígitos, só números
    @Column(nullable = false)
    private String cpf;

    @Column(nullable = false)
    private String celular;

    // AGUARDANDO até a locadora aprovar; BLOQUEADO não consegue pedir
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SituacaoCliente situacao = SituacaoCliente.AGUARDANDO;

    @PrePersist
    void copiarLocadora() {
        if (locadoraId == null && getLocadora() != null) {
            locadoraId = getLocadora().getId();
        }
    }

    @Override
    public String getPerfil() {
        return "CLIENTE";
    }

    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }

    public SituacaoCliente getSituacao() { return situacao; }
    public void setSituacao(SituacaoCliente situacao) { this.situacao = situacao; }

    public String getCelular() { return celular; }
    public void setCelular(String celular) { this.celular = celular; }
}

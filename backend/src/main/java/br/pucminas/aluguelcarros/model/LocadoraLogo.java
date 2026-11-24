package br.pucminas.aluguelcarros.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Bytes do logo, em tabela própria para que listar locadoras nunca os leia. */
@Entity
@Table(name = "locadora_logo")
public class LocadoraLogo {

    @Id
    private Long locadoraId;

    @Column(nullable = false)
    private byte[] bytes;

    protected LocadoraLogo() {
    }

    public LocadoraLogo(Long locadoraId, byte[] bytes) {
        this.locadoraId = locadoraId;
        this.bytes = bytes;
    }

    public Long getLocadoraId() { return locadoraId; }

    public byte[] getBytes() { return bytes; }
    public void setBytes(byte[] bytes) { this.bytes = bytes; }
}

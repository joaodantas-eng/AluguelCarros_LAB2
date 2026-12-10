package br.pucminas.aluguelcarros.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Lembrete de manutenção do carro, com data limite e/ou km limite. Concluído quando concluidoEm não é nulo. */
@Entity
@Table(name = "lembretes_manutencao")
public class LembreteManutencao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "automovel_id")
    private Automovel automovel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoManutencao tipo;

    @Column(length = 80)
    private String descricao;

    private LocalDate dataLimite;

    private Integer kmLimite;

    private LocalDateTime concluidoEm;

    @Column(nullable = false)
    private LocalDateTime criadoEm;

    protected LembreteManutencao() {
    }

    public LembreteManutencao(Automovel automovel, TipoManutencao tipo, String descricao, LocalDate dataLimite,
            Integer kmLimite, LocalDateTime criadoEm) {
        this.automovel = automovel;
        this.tipo = tipo;
        this.descricao = descricao;
        this.dataLimite = dataLimite;
        this.kmLimite = kmLimite;
        this.criadoEm = criadoEm;
    }

    public Long getId() { return id; }
    public Automovel getAutomovel() { return automovel; }
    public TipoManutencao getTipo() { return tipo; }
    public String getDescricao() { return descricao; }
    public LocalDate getDataLimite() { return dataLimite; }
    public Integer getKmLimite() { return kmLimite; }
    public LocalDateTime getConcluidoEm() { return concluidoEm; }
    public void setConcluidoEm(LocalDateTime concluidoEm) { this.concluidoEm = concluidoEm; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}

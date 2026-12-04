package br.pucminas.aluguelcarros.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Período em que a equipe tirou o carro do aluguel (ex.: "Revisão"). Ocupa o carro como um aluguel. */
@Entity
@Table(name = "bloqueios_automovel")
public class BloqueioAutomovel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "automovel_id")
    private Automovel automovel;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(nullable = false)
    private LocalDateTime fim;

    @Column(nullable = false, length = 80)
    private String motivo;

    @Column(nullable = false)
    private LocalDateTime criadoEm;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "criado_por_id")
    private Funcionario criadoPor;

    protected BloqueioAutomovel() {
    }

    public BloqueioAutomovel(Automovel automovel, LocalDateTime inicio, LocalDateTime fim, String motivo,
            LocalDateTime criadoEm, Funcionario criadoPor) {
        this.automovel = automovel;
        this.inicio = inicio;
        this.fim = fim;
        this.motivo = motivo;
        this.criadoEm = criadoEm;
        this.criadoPor = criadoPor;
    }

    public Long getId() { return id; }
    public Automovel getAutomovel() { return automovel; }
    public LocalDateTime getInicio() { return inicio; }
    public LocalDateTime getFim() { return fim; }
    public String getMotivo() { return motivo; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public Funcionario getCriadoPor() { return criadoPor; }
}

package br.pucminas.aluguelcarros.model;

import java.math.BigDecimal;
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

/**
 * Multa de trânsito do carro. O pedido (o aluguel em que o carro estava com um cliente na hora da infração) é
 * achado na criação; nulo quando o carro estava com a locadora ou quando o pedido foi apagado depois.
 */
@Entity
@Table(name = "multas")
public class Multa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "automovel_id")
    private Automovel automovel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private PedidoAluguel pedido;

    @Column(nullable = false)
    private LocalDateTime dataInfracao;

    @Column(nullable = false, length = 120)
    private String descricao;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SituacaoMulta situacao = SituacaoMulta.PENDENTE;

    @Column(nullable = false)
    private LocalDateTime criadaEm;

    protected Multa() {
    }

    public Multa(Automovel automovel, PedidoAluguel pedido, LocalDateTime dataInfracao, String descricao,
            BigDecimal valor, LocalDateTime criadaEm) {
        this.automovel = automovel;
        this.pedido = pedido;
        this.dataInfracao = dataInfracao;
        this.descricao = descricao;
        this.valor = valor;
        this.criadaEm = criadaEm;
    }

    public Long getId() { return id; }
    public Automovel getAutomovel() { return automovel; }
    public PedidoAluguel getPedido() { return pedido; }
    public LocalDateTime getDataInfracao() { return dataInfracao; }
    public String getDescricao() { return descricao; }
    public BigDecimal getValor() { return valor; }
    public SituacaoMulta getSituacao() { return situacao; }
    public void setSituacao(SituacaoMulta situacao) { this.situacao = situacao; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}

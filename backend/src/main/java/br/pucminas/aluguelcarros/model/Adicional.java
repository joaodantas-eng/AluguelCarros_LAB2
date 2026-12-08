package br.pucminas.aluguelcarros.model;

import java.math.BigDecimal;

import br.pucminas.aluguelcarros.regras.ItemAdicional;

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

/** Adicional que a locadora oferece no pedido (ex.: "Cadeirinha infantil", R$ 15,00 por dia). Nunca é apagado. */
@Entity
@Table(name = "adicionais")
public class Adicional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "locadora_id")
    private Locadora locadora;

    @Column(nullable = false, length = 40)
    private String nome;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CobrancaAdicional cobranca;

    @Column(nullable = false)
    private boolean ativo = true;

    // Ordem em que aparece (a de cadastro)
    @Column(nullable = false)
    private int ordem;

    protected Adicional() {
    }

    public Adicional(Locadora locadora, String nome, BigDecimal valor, CobrancaAdicional cobranca, boolean ativo,
            int ordem) {
        this.locadora = locadora;
        this.nome = nome;
        this.valor = valor;
        this.cobranca = cobranca;
        this.ativo = ativo;
        this.ordem = ordem;
    }

    public ItemAdicional comoItem() {
        return new ItemAdicional(valor, cobranca);
    }

    public Long getId() { return id; }
    public Locadora getLocadora() { return locadora; }
    public int getOrdem() { return ordem; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }

    public CobrancaAdicional getCobranca() { return cobranca; }
    public void setCobranca(CobrancaAdicional cobranca) { this.cobranca = cobranca; }

    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}

package br.pucminas.aluguelcarros.model;

import java.math.BigDecimal;

import br.pucminas.aluguelcarros.regras.ItemAdicional;
import br.pucminas.aluguelcarros.regras.RegrasAluguel;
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
 * Retrato de um adicional escolhido no pedido: nome, valor e cobrança de quando o pedido foi feito e quanto
 * deu no aluguel (valorTotal). Mudar o adicional da locadora depois não muda este retrato.
 */
@Entity
@Table(name = "pedido_adicionais")
public class PedidoAdicional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private PedidoAluguel pedido;

    // O adicional de origem (só para saber se a escolha mudou na edição); nulo se não existir mais
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "adicional_id")
    private Adicional adicional;

    @Column(nullable = false, length = 40)
    private String nome;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CobrancaAdicional cobranca;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valorTotal;

    protected PedidoAdicional() {
    }

    public PedidoAdicional(PedidoAluguel pedido, Adicional adicional, BigDecimal valorTotal) {
        this.pedido = pedido;
        this.adicional = adicional;
        this.nome = adicional.getNome();
        this.valor = adicional.getValor();
        this.cobranca = adicional.getCobranca();
        this.valorTotal = valorTotal;
    }

    // O adicional como foi gravado, para refazer o preço
    public ItemAdicional comoItem() {
        return new ItemAdicional(valor, cobranca);
    }

    // Novo número de diárias: refaz o valor deste adicional com o preço já gravado
    public void recalcular(int diarias) {
        this.valorTotal = RegrasAluguel.valorDoAdicional(comoItem(), diarias);
    }

    public Long getId() { return id; }
    public PedidoAluguel getPedido() { return pedido; }
    public String getNome() { return nome; }
    public BigDecimal getValor() { return valor; }
    public CobrancaAdicional getCobranca() { return cobranca; }
    public BigDecimal getValorTotal() { return valorTotal; }

    // Id do adicional de origem sem carregar o adicional; nulo se ele não existe mais
    public Long getAdicionalId() { return adicional == null ? null : adicional.getId(); }
}

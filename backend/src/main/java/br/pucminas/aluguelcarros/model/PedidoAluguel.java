package br.pucminas.aluguelcarros.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Pedido de aluguel feito por um cliente para um automóvel.
 * Depois é avaliado por um funcionário da locadora.
 * Os valores (diária, quantidade e total) ficam congelados no momento do pedido.
 */
@Entity
@Table(name = "pedidos_aluguel")
public class PedidoAluguel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Trava otimista: a segunda gravação concorrente do mesmo pedido falha em vez de apagar a primeira
    @Version
    private Long versao;

    @ManyToOne(optional = false)
    @JoinColumn(name = "locadora_id")
    private Locadora locadora;

    // Nulo quando o cliente excluiu a conta e o pedido ficou guardado por causa do contrato assinado
    @ManyToOne(optional = true)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "automovel_id")
    private Automovel automovel;

    @Column(nullable = false)
    private LocalDateTime retirada;

    @Column(nullable = false)
    private LocalDateTime devolucao;

    // Preenchida quando o pedido passa para DEVOLVIDO
    private LocalDateTime devolucaoReal;

    private String observacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusPedido status = StatusPedido.EM_ANALISE;

    // Definido pelo service a partir do Clock injetável (America/Sao_Paulo)
    @Column(nullable = false)
    private LocalDateTime criadoEm;

    // Preenchidos quando um funcionário avalia o pedido
    @ManyToOne
    @JoinColumn(name = "avaliado_por_id")
    private Funcionario avaliadoPor;

    private String parecer;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valorDiaria;

    @Column(nullable = false)
    private Integer quantidadeDiarias;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valorTotal;

    // O cliente só pode cancelar enquanto o pedido está em análise
    public boolean podeSerAlteradoPeloCliente() {
        return status == StatusPedido.EM_ANALISE;
    }

    public Long getVersao() { return versao; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Locadora getLocadora() { return locadora; }
    public void setLocadora(Locadora locadora) { this.locadora = locadora; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Automovel getAutomovel() { return automovel; }
    public void setAutomovel(Automovel automovel) { this.automovel = automovel; }

    public LocalDateTime getRetirada() { return retirada; }
    public void setRetirada(LocalDateTime retirada) { this.retirada = retirada; }

    public LocalDateTime getDevolucao() { return devolucao; }
    public void setDevolucao(LocalDateTime devolucao) { this.devolucao = devolucao; }

    public LocalDateTime getDevolucaoReal() { return devolucaoReal; }
    public void setDevolucaoReal(LocalDateTime devolucaoReal) { this.devolucaoReal = devolucaoReal; }

    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }

    public StatusPedido getStatus() { return status; }
    public void setStatus(StatusPedido status) { this.status = status; }

    public LocalDateTime getCriadoEm() { return criadoEm; }
    public void setCriadoEm(LocalDateTime criadoEm) { this.criadoEm = criadoEm; }

    public Funcionario getAvaliadoPor() { return avaliadoPor; }
    public void setAvaliadoPor(Funcionario avaliadoPor) { this.avaliadoPor = avaliadoPor; }

    public String getParecer() { return parecer; }
    public void setParecer(String parecer) { this.parecer = parecer; }

    public BigDecimal getValorDiaria() { return valorDiaria; }
    public void setValorDiaria(BigDecimal valorDiaria) { this.valorDiaria = valorDiaria; }

    public Integer getQuantidadeDiarias() { return quantidadeDiarias; }
    public void setQuantidadeDiarias(Integer quantidadeDiarias) { this.quantidadeDiarias = quantidadeDiarias; }

    public BigDecimal getValorTotal() { return valorTotal; }
    public void setValorTotal(BigDecimal valorTotal) { this.valorTotal = valorTotal; }
}

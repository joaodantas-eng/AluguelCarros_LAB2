package br.pucminas.aluguelcarros.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import br.pucminas.aluguelcarros.regras.Extras;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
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

    // Quando a devolução foi registrada no sistema (a primeira vez; a correção do dono não muda). Conta o prazo
    // de 48 h para apagar fotos da devolução da vistoria. Nula nos pedidos devolvidos antes de existir a coluna.
    private LocalDateTime devolucaoRegistradaEm;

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

    // Desconto por período aplicado quando o pedido foi feito (0 = sem desconto); valorTotal já vem com ele
    @Column(nullable = false)
    private int descontoPct;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valorDesconto = BigDecimal.ZERO.setScale(2);

    // A faixa que deu o desconto (7 ou 30 diárias); nula sem desconto
    private Integer faixaDescontoDias;

    // Soma dos adicionais escolhidos (já dentro do valorTotal; o desconto não vale para eles)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valorAdicionais = BigDecimal.ZERO.setScale(2);

    // Retrato dos adicionais escolhidos, na ordem em que foram gravados
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<PedidoAdicional> adicionais = new ArrayList<>();

    // Retrato das regras do aluguel da locadora no momento do pedido. Nulo quer dizer "sem regra"
    // (pedidos antigos); sem limite de km quer dizer quilometragem livre.
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private RegraCombustivel regraCombustivel;

    private Integer kmLimiteDia;

    @Column(precision = 10, scale = 2)
    private BigDecimal valorKmExcedente;

    @Column(precision = 10, scale = 2)
    private BigDecimal franquiaSeguro;

    @Column(precision = 10, scale = 2)
    private BigDecimal taxaAtrasoHora;

    // O site só registra o pagamento; "pago" guarda o momento em que a equipe marcou
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoPagamento situacaoPagamento = SituacaoPagamento.A_COMBINAR;

    private LocalDateTime pagoEm;

    // Km do painel e nível de combustível na retirada e na devolução (opcionais)
    private Integer kmRetirada;

    private Integer kmDevolucao;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private NivelCombustivel combustivelRetirada;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private NivelCombustivel combustivelDevolucao;

    // Extras calculados na devolução (regras.Extras) com as regras gravadas neste pedido; nulo = não calculado
    private Integer kmExcedente;

    @Column(precision = 10, scale = 2)
    private BigDecimal valorKmExtra;

    private Integer horasAtraso;

    @Column(precision = 10, scale = 2)
    private BigDecimal valorAtraso;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valorExtras = BigDecimal.ZERO.setScale(2);

    // O pagamento dos extras é separado do pagamento do aluguel (só importa com valorExtras > 0)
    @Column(nullable = false)
    private boolean extrasPagos;

    // O cliente só pode cancelar enquanto o pedido está em análise
    public boolean podeSerAlteradoPeloCliente() {
        return status == StatusPedido.EM_ANALISE;
    }

    // Copia as regras atuais da locadora para o pedido (só na criação); com km livre, não guarda limite
    public void retratarRegrasDe(Locadora l) {
        regraCombustivel = l.getRegraCombustivel();
        kmLimiteDia = l.isKmLivre() ? null : l.getKmLimiteDia();
        valorKmExcedente = l.isKmLivre() ? null : l.getValorKmExcedente();
        franquiaSeguro = l.getFranquiaSeguro();
        taxaAtrasoHora = l.getTaxaAtrasoHora();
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
    public LocalDateTime getDevolucaoRegistradaEm() { return devolucaoRegistradaEm; }
    public void setDevolucaoRegistradaEm(LocalDateTime devolucaoRegistradaEm) { this.devolucaoRegistradaEm = devolucaoRegistradaEm; }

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

    public int getDescontoPct() { return descontoPct; }
    public void setDescontoPct(int descontoPct) { this.descontoPct = descontoPct; }

    public BigDecimal getValorDesconto() { return valorDesconto; }
    public void setValorDesconto(BigDecimal valorDesconto) { this.valorDesconto = valorDesconto; }

    public BigDecimal getValorAdicionais() { return valorAdicionais; }
    public void setValorAdicionais(BigDecimal valorAdicionais) { this.valorAdicionais = valorAdicionais; }

    public List<PedidoAdicional> getAdicionais() { return adicionais; }

    // Troca o retrato dos adicionais (pedido novo ou nova cotação)
    public void trocarAdicionais(List<PedidoAdicional> novos) {
        adicionais.clear();
        adicionais.addAll(novos);
    }

    public Integer getFaixaDescontoDias() { return faixaDescontoDias; }
    public void setFaixaDescontoDias(Integer faixaDescontoDias) { this.faixaDescontoDias = faixaDescontoDias; }

    public SituacaoPagamento getSituacaoPagamento() { return situacaoPagamento; }
    public void setSituacaoPagamento(SituacaoPagamento situacaoPagamento) { this.situacaoPagamento = situacaoPagamento; }

    public LocalDateTime getPagoEm() { return pagoEm; }
    public void setPagoEm(LocalDateTime pagoEm) { this.pagoEm = pagoEm; }

    public RegraCombustivel getRegraCombustivel() { return regraCombustivel; }
    public void setRegraCombustivel(RegraCombustivel regraCombustivel) { this.regraCombustivel = regraCombustivel; }

    public Integer getKmLimiteDia() { return kmLimiteDia; }
    public void setKmLimiteDia(Integer kmLimiteDia) { this.kmLimiteDia = kmLimiteDia; }

    public BigDecimal getValorKmExcedente() { return valorKmExcedente; }
    public void setValorKmExcedente(BigDecimal valorKmExcedente) { this.valorKmExcedente = valorKmExcedente; }

    public BigDecimal getFranquiaSeguro() { return franquiaSeguro; }
    public void setFranquiaSeguro(BigDecimal franquiaSeguro) { this.franquiaSeguro = franquiaSeguro; }

    public BigDecimal getTaxaAtrasoHora() { return taxaAtrasoHora; }
    public void setTaxaAtrasoHora(BigDecimal taxaAtrasoHora) { this.taxaAtrasoHora = taxaAtrasoHora; }

    public Integer getKmRetirada() { return kmRetirada; }
    public void setKmRetirada(Integer kmRetirada) { this.kmRetirada = kmRetirada; }

    public Integer getKmDevolucao() { return kmDevolucao; }
    public void setKmDevolucao(Integer kmDevolucao) { this.kmDevolucao = kmDevolucao; }

    public NivelCombustivel getCombustivelRetirada() { return combustivelRetirada; }
    public void setCombustivelRetirada(NivelCombustivel combustivelRetirada) { this.combustivelRetirada = combustivelRetirada; }

    public NivelCombustivel getCombustivelDevolucao() { return combustivelDevolucao; }
    public void setCombustivelDevolucao(NivelCombustivel combustivelDevolucao) { this.combustivelDevolucao = combustivelDevolucao; }

    public Integer getKmExcedente() { return kmExcedente; }
    public Integer getHorasAtraso() { return horasAtraso; }
    public BigDecimal getValorKmExtra() { return valorKmExtra; }
    public BigDecimal getValorAtraso() { return valorAtraso; }
    public BigDecimal getValorExtras() { return valorExtras; }

    public boolean isExtrasPagos() { return extrasPagos; }
    public void setExtrasPagos(boolean extrasPagos) { this.extrasPagos = extrasPagos; }

    // Grava os extras calculados na devolução
    public void aplicarExtras(Extras extras) {
        kmExcedente = extras.kmExcedente();
        valorKmExtra = extras.valorKmExtra();
        horasAtraso = extras.horasAtraso();
        valorAtraso = extras.valorAtraso();
        valorExtras = extras.valorExtras();
    }
}

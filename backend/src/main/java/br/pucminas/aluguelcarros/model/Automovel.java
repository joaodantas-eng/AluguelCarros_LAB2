package br.pucminas.aluguelcarros.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/** Carro anunciado por uma locadora. A placa nunca aparece na vitrine pública. */
@Entity
@Table(name = "automoveis")
public class Automovel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "locadora_id")
    private Locadora locadora;

    @Column(nullable = false)
    private String marca;

    @Column(nullable = false)
    private String modelo;

    @Column(nullable = false)
    private Integer ano;

    @Column(nullable = false)
    private String cor;

    // Única dentro da locadora
    @Column(nullable = false)
    private String placa;

    // O "Nº 07" do chaveiro, único dentro da locadora
    @Column(nullable = false)
    private Integer numeroFrota;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Categoria categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Cambio cambio;

    @Column(nullable = false)
    private Integer lugares;

    @Column(nullable = false)
    private Integer malas;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valorDiaria;

    // Anúncio visível na vitrine
    @Column(nullable = false)
    private boolean ativo = true;

    // Documentos que a locadora pede (ficam na tabela automovel_documentos)
    // SELECT (e não JOIN): duas coleções EAGER juntas num só join multiplicariam as linhas; o lote vem de default_batch_fetch_size
    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SELECT)
    @CollectionTable(name = "automovel_documentos", joinColumns = @JoinColumn(name = "automovel_id"))
    @Column(name = "documento")
    @Enumerated(EnumType.STRING)
    private Set<DocumentoExigido> documentosExigidos = EnumSet.noneOf(DocumentoExigido.class);

    // Texto livre, ex.: "caução de R$ 500"
    private String observacaoDocumentos;

    // Código da tabela FIPE e combustível, opcionais
    @Column(length = 10)
    private String codigoFipe;

    @Column(length = 30)
    private String combustivel;

    // Caução cobrada na retirada (opcional)
    @Column(precision = 10, scale = 2)
    private BigDecimal caucao;

    // Itens incluídos no aluguel, na ordem em que o dono escreveu (tabela automovel_itens_incluidos)
    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SELECT)
    @CollectionTable(name = "automovel_itens_incluidos", joinColumns = @JoinColumn(name = "automovel_id"))
    @OrderColumn(name = "ordem")
    @Column(name = "item", length = 60, nullable = false)
    private List<String> itensIncluidos = new ArrayList<>();

    @Column(nullable = false)
    private boolean arCondicionado = false;

    // Este carro sempre exige aprovação do pedido, mesmo se o cliente já estiver aprovado
    @Column(nullable = false)
    private boolean aprovacaoPropria = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Locadora getLocadora() { return locadora; }
    public void setLocadora(Locadora locadora) { this.locadora = locadora; }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }

    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }

    public Integer getAno() { return ano; }
    public void setAno(Integer ano) { this.ano = ano; }

    public String getCor() { return cor; }
    public void setCor(String cor) { this.cor = cor; }

    public String getPlaca() { return placa; }
    public void setPlaca(String placa) { this.placa = placa; }

    public Integer getNumeroFrota() { return numeroFrota; }
    public void setNumeroFrota(Integer numeroFrota) { this.numeroFrota = numeroFrota; }

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

    public Cambio getCambio() { return cambio; }
    public void setCambio(Cambio cambio) { this.cambio = cambio; }

    public Integer getLugares() { return lugares; }
    public void setLugares(Integer lugares) { this.lugares = lugares; }

    public Integer getMalas() { return malas; }
    public void setMalas(Integer malas) { this.malas = malas; }

    public BigDecimal getValorDiaria() { return valorDiaria; }
    public void setValorDiaria(BigDecimal valorDiaria) { this.valorDiaria = valorDiaria; }

    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }

    public Set<DocumentoExigido> getDocumentosExigidos() { return documentosExigidos; }
    public void setDocumentosExigidos(Set<DocumentoExigido> documentosExigidos) { this.documentosExigidos = documentosExigidos; }

    public String getObservacaoDocumentos() { return observacaoDocumentos; }
    public void setObservacaoDocumentos(String observacaoDocumentos) { this.observacaoDocumentos = observacaoDocumentos; }

    public String getCodigoFipe() { return codigoFipe; }
    public void setCodigoFipe(String codigoFipe) { this.codigoFipe = codigoFipe; }

    public BigDecimal getCaucao() { return caucao; }
    public void setCaucao(BigDecimal caucao) { this.caucao = caucao; }

    public List<String> getItensIncluidos() { return itensIncluidos; }
    public void setItensIncluidos(List<String> itensIncluidos) { this.itensIncluidos = itensIncluidos; }

    public boolean isArCondicionado() { return arCondicionado; }
    public void setArCondicionado(boolean arCondicionado) { this.arCondicionado = arCondicionado; }

    public boolean isAprovacaoPropria() { return aprovacaoPropria; }
    public void setAprovacaoPropria(boolean aprovacaoPropria) { this.aprovacaoPropria = aprovacaoPropria; }

    public String getCombustivel() { return combustivel; }
    public void setCombustivel(String combustivel) { this.combustivel = combustivel; }
}

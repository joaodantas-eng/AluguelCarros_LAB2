package br.pucminas.aluguelcarros.contrato;

import java.time.LocalDate;
import java.time.LocalDateTime;

import br.pucminas.aluguelcarros.model.PedidoAluguel;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Contrato de locação de um pedido: os PDFs ficam em colunas bytea.
 * Endereço, CNH e RG do cliente existem só dentro dos PDFs, nunca em coluna.
 */
@Entity
@Table(name = "contratos_locacao")
public class ContratoLocacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private PedidoAluguel pedido;

    @Column(nullable = false)
    private Long locadoraId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SituacaoContrato situacao = SituacaoContrato.AGUARDANDO_CLIENTE;

    @Column(nullable = false, length = 12, unique = true)
    private String codigo;

    @Basic(fetch = FetchType.LAZY)
    private byte[] pdfGerado;
    @Column(length = 64)
    private String hashGerado;
    private LocalDateTime geradoEm;

    @Basic(fetch = FetchType.LAZY)
    private byte[] pdfCliente;
    @Column(length = 64)
    private String hashCliente;
    private LocalDateTime clienteEnviouEm;

    @Basic(fetch = FetchType.LAZY)
    private byte[] pdfFinal;
    @Column(length = 64)
    private String hashFinal;
    private LocalDateTime finalEnviadoEm;
    private Long finalEnviadoPorId;

    private Long balcaoPorId;
    private LocalDateTime balcaoEm;

    @Column(nullable = false)
    private boolean conferidoPorCodigo;

    @Column(length = 150)
    private String clienteNome;
    @Column(length = 11)
    private String clienteCpf;

    private LocalDate guardarAte;

    protected ContratoLocacao() {
    }

    public ContratoLocacao(PedidoAluguel pedido, Long locadoraId, String codigo) {
        this.pedido = pedido;
        this.locadoraId = locadoraId;
        this.codigo = codigo;
    }

    public Long getId() { return id; }
    public PedidoAluguel getPedido() { return pedido; }
    public Long getLocadoraId() { return locadoraId; }

    public SituacaoContrato getSituacao() { return situacao; }
    public void setSituacao(SituacaoContrato situacao) { this.situacao = situacao; }

    public String getCodigo() { return codigo; }

    public byte[] getPdfGerado() { return pdfGerado; }
    public void setPdfGerado(byte[] pdfGerado) { this.pdfGerado = pdfGerado; }
    public String getHashGerado() { return hashGerado; }
    public void setHashGerado(String hashGerado) { this.hashGerado = hashGerado; }
    public LocalDateTime getGeradoEm() { return geradoEm; }
    public void setGeradoEm(LocalDateTime geradoEm) { this.geradoEm = geradoEm; }

    public byte[] getPdfCliente() { return pdfCliente; }
    public void setPdfCliente(byte[] pdfCliente) { this.pdfCliente = pdfCliente; }
    public String getHashCliente() { return hashCliente; }
    public void setHashCliente(String hashCliente) { this.hashCliente = hashCliente; }
    public LocalDateTime getClienteEnviouEm() { return clienteEnviouEm; }
    public void setClienteEnviouEm(LocalDateTime clienteEnviouEm) { this.clienteEnviouEm = clienteEnviouEm; }

    public byte[] getPdfFinal() { return pdfFinal; }
    public void setPdfFinal(byte[] pdfFinal) { this.pdfFinal = pdfFinal; }
    public String getHashFinal() { return hashFinal; }
    public void setHashFinal(String hashFinal) { this.hashFinal = hashFinal; }
    public LocalDateTime getFinalEnviadoEm() { return finalEnviadoEm; }
    public void setFinalEnviadoEm(LocalDateTime finalEnviadoEm) { this.finalEnviadoEm = finalEnviadoEm; }
    public Long getFinalEnviadoPorId() { return finalEnviadoPorId; }
    public void setFinalEnviadoPorId(Long finalEnviadoPorId) { this.finalEnviadoPorId = finalEnviadoPorId; }

    public Long getBalcaoPorId() { return balcaoPorId; }
    public void setBalcaoPorId(Long balcaoPorId) { this.balcaoPorId = balcaoPorId; }
    public LocalDateTime getBalcaoEm() { return balcaoEm; }
    public void setBalcaoEm(LocalDateTime balcaoEm) { this.balcaoEm = balcaoEm; }

    public boolean isConferidoPorCodigo() { return conferidoPorCodigo; }
    public void setConferidoPorCodigo(boolean conferidoPorCodigo) { this.conferidoPorCodigo = conferidoPorCodigo; }

    public String getClienteNome() { return clienteNome; }
    public void setClienteNome(String clienteNome) { this.clienteNome = clienteNome; }
    public String getClienteCpf() { return clienteCpf; }
    public void setClienteCpf(String clienteCpf) { this.clienteCpf = clienteCpf; }

    public LocalDate getGuardarAte() { return guardarAte; }
    public void setGuardarAte(LocalDate guardarAte) { this.guardarAte = guardarAte; }
}

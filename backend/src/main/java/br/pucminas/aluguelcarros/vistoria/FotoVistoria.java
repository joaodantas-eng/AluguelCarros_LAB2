package br.pucminas.aluguelcarros.vistoria;

import java.time.LocalDateTime;

import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.PedidoAluguel;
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
 * Foto da vistoria de um pedido, na retirada ou na devolução. O conteúdo nunca muda. A foto segue o pedido:
 * o banco a apaga junto com ele (ON DELETE CASCADE).
 */
@Entity
@Table(name = "fotos_vistoria")
public class FotoVistoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private PedidoAluguel pedido;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MomentoVistoria momento;

    // Posição dentro do momento, de 0 a n-1
    @Column(nullable = false)
    private int ordem;

    // Tipo detectado pelos bytes, ex.: image/jpeg
    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(nullable = false)
    private byte[] bytes;

    @Column(nullable = false)
    private LocalDateTime criadaEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enviada_por_id")
    private Funcionario enviadaPor;

    protected FotoVistoria() {
    }

    public FotoVistoria(PedidoAluguel pedido, MomentoVistoria momento, int ordem, String tipo, byte[] bytes,
            LocalDateTime criadaEm, Funcionario enviadaPor) {
        this.pedido = pedido;
        this.momento = momento;
        this.ordem = ordem;
        this.tipo = tipo;
        this.bytes = bytes;
        this.criadaEm = criadaEm;
        this.enviadaPor = enviadaPor;
    }

    public Long getId() { return id; }
    public PedidoAluguel getPedido() { return pedido; }
    public MomentoVistoria getMomento() { return momento; }
    public int getOrdem() { return ordem; }
    public String getTipo() { return tipo; }
    public byte[] getBytes() { return bytes; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
    public Funcionario getEnviadaPor() { return enviadaPor; }
}

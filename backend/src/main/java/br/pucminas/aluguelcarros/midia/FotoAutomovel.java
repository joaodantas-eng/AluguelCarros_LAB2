package br.pucminas.aluguelcarros.midia;

import java.time.LocalDateTime;

import br.pucminas.aluguelcarros.model.Automovel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Foto de um carro. O conteúdo de uma foto nunca muda: trocar a foto é enviar outra. */
@Entity
@Table(name = "fotos_automovel")
public class FotoAutomovel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "automovel_id")
    private Automovel automovel;

    // Posição na galeria, de 0 a n-1; a de ordem 0 é a capa
    @Column(nullable = false)
    private int ordem;

    // Tipo detectado pelos bytes, ex.: image/png
    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(nullable = false)
    private byte[] bytes;

    @Column(nullable = false)
    private LocalDateTime criadaEm;

    protected FotoAutomovel() {
    }

    public FotoAutomovel(Automovel automovel, int ordem, String tipo, byte[] bytes, LocalDateTime criadaEm) {
        this.automovel = automovel;
        this.ordem = ordem;
        this.tipo = tipo;
        this.bytes = bytes;
        this.criadaEm = criadaEm;
    }

    public Long getId() { return id; }
    public Automovel getAutomovel() { return automovel; }
    public int getOrdem() { return ordem; }
    public String getTipo() { return tipo; }
    public byte[] getBytes() { return bytes; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}

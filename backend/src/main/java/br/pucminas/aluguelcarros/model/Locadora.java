package br.pucminas.aluguelcarros.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Empresa de aluguel de carros (cada uma tem a sua vitrine, identificada pelo slug). */
@Entity
@Table(name = "locadoras")
public class Locadora {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    // Aparece na URL da vitrine pública
    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false, unique = true)
    private String cnpj;

    // Cor da marca em hexadecimal, ex.: #1A5FD0
    @Column(nullable = false)
    private String corPrincipal;

    private String logoUrl;

    // Endereço de retirada dos carros
    @Column(nullable = false)
    private String endereco;

    @Column(nullable = false)
    private String telefone;

    // Número que recebe os documentos dos clientes
    @Column(nullable = false)
    private String whatsapp;

    // Folga mínima (em dias) entre dois aluguéis do mesmo carro
    @Column(nullable = false)
    private Integer intervaloEntreAlugueisDias = 1;

    @Column(nullable = false)
    private boolean ativa = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getCnpj() { return cnpj; }
    public void setCnpj(String cnpj) { this.cnpj = cnpj; }

    public String getCorPrincipal() { return corPrincipal; }
    public void setCorPrincipal(String corPrincipal) { this.corPrincipal = corPrincipal; }

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }

    public String getEndereco() { return endereco; }
    public void setEndereco(String endereco) { this.endereco = endereco; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public String getWhatsapp() { return whatsapp; }
    public void setWhatsapp(String whatsapp) { this.whatsapp = whatsapp; }

    public Integer getIntervaloEntreAlugueisDias() { return intervaloEntreAlugueisDias; }
    public void setIntervaloEntreAlugueisDias(Integer intervaloEntreAlugueisDias) { this.intervaloEntreAlugueisDias = intervaloEntreAlugueisDias; }

    public boolean isAtiva() { return ativa; }
    public void setAtiva(boolean ativa) { this.ativa = ativa; }
}

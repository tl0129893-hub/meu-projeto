package br.com.setrem.extrato.modelo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Categoria de um lançamento: Mercado, Transporte, Salário... */
@Entity
@Table(name = "categoria")
public class Categoria extends PanacheEntity {

    @NotBlank(message = "Informe o nome da categoria")
    @Size(max = 60)
    @Column(nullable = false, length = 60)
    public String nome;

    /** Cor usada no site, no formato #RRGGBB. */
    @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Cor deve estar no formato #RRGGBB")
    @Column(length = 7)
    public String cor;

    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    public Usuario usuario;
}

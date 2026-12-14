package br.com.setrem.extrato.modelo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Conta bancária (corrente, poupança...). O saldo é calculado a partir das transações. */
@Entity
@Table(name = "conta")
public class Conta extends PanacheEntity {

    @NotBlank(message = "Informe o nome da conta")
    @Size(max = 60)
    @Column(nullable = false, length = 60)
    public String nome;

    @Size(max = 60)
    @Column(length = 60)
    public String banco;

    @Size(max = 10)
    @Column(length = 10)
    public String agencia;

    @Size(max = 20)
    @Column(length = 20)
    public String numero;

    @NotNull(message = "Informe o saldo inicial")
    @Digits(integer = 13, fraction = 2)
    @Column(nullable = false, precision = 15, scale = 2)
    public BigDecimal saldoInicial = BigDecimal.ZERO;

    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    public Usuario usuario;
}

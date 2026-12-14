package br.com.setrem.extrato.modelo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Um lançamento do extrato. O valor é sempre positivo; o tipo diz se entra ou sai. */
@Entity
@Table(name = "transacao")
public class Transacao extends PanacheEntity {

    @Column(nullable = false)
    public LocalDate data;

    @Column(nullable = false, length = 120)
    public String descricao;

    @Column(nullable = false, precision = 15, scale = 2)
    public BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    public TipoTransacao tipo;

    @ManyToOne(optional = false)
    public Conta conta;

    @ManyToOne
    public Categoria categoria;

    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    public Usuario usuario;

    /** Preenchido quando o lançamento foi gerado por uma transferência entre contas. */
    @JsonIgnore
    @ManyToOne
    public Transferencia transferencia;

    /** Id da transferência (ou null), enviado no JSON para o site saber que é uma transferência. */
    public Long getTransferenciaId() {
        return transferencia == null ? null : transferencia.id;
    }

    /** Valor com sinal: positivo para entrada, negativo para saída. */
    public BigDecimal valorComSinal() {
        return tipo == TipoTransacao.SAIDA ? valor.negate() : valor;
    }
}

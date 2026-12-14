package br.com.setrem.extrato.modelo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Transferência entre duas contas do mesmo usuário.
 * <p>
 * Ela gera duas {@link Transacao}: uma SAIDA na conta de origem e uma ENTRADA na
 * conta de destino, ambas apontando para esta transferência. Assim o saldo de cada
 * conta muda, mas o saldo geral (soma das contas) continua o mesmo.
 */
@Entity
@Table(name = "transferencia")
public class Transferencia extends PanacheEntity {

    @Column(nullable = false)
    public LocalDate data;

    @Column(nullable = false, length = 120)
    public String descricao;

    @Column(nullable = false, precision = 15, scale = 2)
    public BigDecimal valor;

    @ManyToOne(optional = false)
    public Conta origem;

    @ManyToOne(optional = false)
    public Conta destino;

    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    public Usuario usuario;
}

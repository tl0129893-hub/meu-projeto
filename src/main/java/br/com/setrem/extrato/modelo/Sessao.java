package br.com.setrem.extrato.modelo;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Registro de cada JWT emitido no login.
 * <p>
 * O JWT em si fica no cookie httpOnly do navegador. Aqui guardamos só o
 * identificador dele (claim "jti"). Assim, no logout, apagamos o registro e o
 * JWT deixa de valer na hora, mesmo que ainda não tenha expirado.
 */
@Entity
@Table(name = "sessao")
public class Sessao extends PanacheEntity {

    /** Claim "jti" (JWT ID) do token emitido. */
    @Column(name = "token", nullable = false, unique = true, length = 64)
    public String jti;

    @ManyToOne(optional = false)
    public Usuario usuario;

    @Column(nullable = false)
    public LocalDateTime expiraEm;
}

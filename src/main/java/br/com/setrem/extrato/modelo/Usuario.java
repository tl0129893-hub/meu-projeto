package br.com.setrem.extrato.modelo;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Pessoa que entrou no site com a conta Google (ou o usuário de teste).
 */
@Entity
@Table(name = "usuario")
public class Usuario extends PanacheEntity {

    @Column(nullable = false, unique = true, length = 150)
    public String email;

    @Column(length = 150)
    public String nome;

    @Column(length = 500)
    public String foto;

    /** Hash BCrypt da senha (nulo para quem só entra com o Google). Nunca a senha em texto. */
    @Column(length = 100)
    public String senhaHash;

    @Column(nullable = false)
    public LocalDateTime criadoEm = LocalDateTime.now();

    public static Usuario porEmail(String email) {
        return find("email", email).firstResult();
    }
}

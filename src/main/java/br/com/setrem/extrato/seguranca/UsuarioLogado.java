package br.com.setrem.extrato.seguranca;

import br.com.setrem.extrato.modelo.Usuario;
import jakarta.enterprise.context.RequestScoped;

/**
 * Guarda quem fez a requisição atual. É preenchido pelo {@link FiltroAutenticacao}
 * a partir do JWT e usado pelos controllers para mostrar só os dados daquele usuário.
 */
@RequestScoped
public class UsuarioLogado {

    private Long id;
    private String jti;

    void definir(Long usuarioId, String jti) {
        this.id = usuarioId;
        this.jti = jti;
    }

    public Long id() {
        return id;
    }

    /** Identificador do JWT desta requisição (usado no logout). */
    public String jti() {
        return jti;
    }

    /** Referência ao usuário para gravar em novas entidades (não faz SELECT). */
    public Usuario referencia() {
        return Usuario.getEntityManager().getReference(Usuario.class, id);
    }
}

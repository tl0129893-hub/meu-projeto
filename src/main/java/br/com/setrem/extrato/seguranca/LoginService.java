package br.com.setrem.extrato.seguranca;

import br.com.setrem.extrato.modelo.Usuario;
import br.com.setrem.extrato.recurso.ApiErro;
import br.com.setrem.extrato.servico.DadosExemplo;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** Cadastro e login: e-mail e senha (BCrypt), Google ou usuário de teste. */
@ApplicationScoped
public class LoginService {

    @Inject
    DadosExemplo dadosExemplo;

    @ConfigProperty(name = "app.dados-exemplo", defaultValue = "true")
    boolean criarDadosExemplo;

    /** Cria a conta com e-mail e senha. A senha é guardada só como hash BCrypt. */
    @Transactional
    public Usuario cadastrar(String nome, String email, String senha) {
        String emailNormalizado = email.trim().toLowerCase();
        if (Usuario.porEmail(emailNormalizado) != null) {
            throw ApiErro.excecao(Response.Status.CONFLICT, "Já existe uma conta com esse e-mail.");
        }
        Usuario usuario = novo(emailNormalizado, nome.trim(), null);
        usuario.senhaHash = BcryptUtil.bcryptHash(senha);
        return usuario;
    }

    @Transactional
    public Usuario entrarComSenha(String email, String senha) {
        Usuario usuario = Usuario.porEmail(email.trim().toLowerCase());
        if (usuario == null || usuario.senhaHash == null || !BcryptUtil.matches(senha, usuario.senhaHash)) {
            // Mesma mensagem nos dois casos para não revelar quais e-mails existem.
            throw ApiErro.excecao(Response.Status.UNAUTHORIZED, "E-mail ou senha incorretos.");
        }
        return usuario;
    }

    /** Login sem senha (Google já conferiu a identidade, ou usuário de teste). */
    @Transactional
    public Usuario entrar(String email, String nome, String foto) {
        Usuario usuario = Usuario.porEmail(email);
        if (usuario == null) {
            return novo(email, nome, foto);
        }
        usuario.nome = nome;
        usuario.foto = foto;
        return usuario;
    }

    private Usuario novo(String email, String nome, String foto) {
        Usuario usuario = new Usuario();
        usuario.email = email;
        usuario.nome = nome;
        usuario.foto = foto;
        usuario.persist();
        if (criarDadosExemplo) {
            dadosExemplo.criarPara(usuario);
        }
        return usuario;
    }
}

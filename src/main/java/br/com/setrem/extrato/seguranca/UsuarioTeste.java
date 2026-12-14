package br.com.setrem.extrato.seguranca;

import br.com.setrem.extrato.modelo.Usuario;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Usuário de teste para a apresentação: e-mail {@value #EMAIL}, senha em app.login-teste.senha.
 * <p>
 * Ao iniciar (com app.login-teste=true), garante que ele existe, com os dados de exemplo,
 * e que tem senha. A senha é guardada só como hash BCrypt, como em qualquer conta.
 * Se o usuário já tiver senha, ela não é trocada.
 */
@ApplicationScoped
public class UsuarioTeste {

    public static final String EMAIL = "teste@extrato.local";
    public static final String NOME = "Usuário de Teste";

    @Inject
    LoginService login;

    @ConfigProperty(name = "app.login-teste", defaultValue = "false")
    boolean ligado;

    @ConfigProperty(name = "app.login-teste.senha", defaultValue = "teste123")
    String senha;

    @Transactional
    void aoIniciar(@Observes StartupEvent evento) {
        if (!ligado) {
            return;
        }
        Usuario usuario = Usuario.porEmail(EMAIL);
        if (usuario == null) {
            usuario = login.entrar(EMAIL, NOME, null);
        }
        if (usuario.senhaHash == null) {
            usuario.senhaHash = BcryptUtil.bcryptHash(senha);
        }
    }
}

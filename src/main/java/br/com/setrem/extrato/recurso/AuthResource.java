package br.com.setrem.extrato.recurso;

import br.com.setrem.extrato.modelo.Usuario;
import br.com.setrem.extrato.seguranca.GoogleTokenVerifier;
import br.com.setrem.extrato.seguranca.LoginService;
import br.com.setrem.extrato.seguranca.SessaoService;
import br.com.setrem.extrato.seguranca.UsuarioLogado;
import br.com.setrem.extrato.seguranca.UsuarioTeste;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Login e logout. Todo login bem-sucedido responde com o cookie httpOnly que carrega o JWT.
 * <ul>
 *   <li>GET  /api/auth/config   - diz ao site qual Client ID do Google usar</li>
 *   <li>POST /api/auth/cadastro - cria conta com nome, e-mail e senha</li>
 *   <li>POST /api/auth/login    - entra com e-mail e senha</li>
 *   <li>POST /api/auth/google   - recebe o token do botão do Google</li>
 *   <li>POST /api/auth/teste    - entra como usuário de teste (se habilitado)</li>
 *   <li>GET  /api/auth/me       - dados de quem está logado</li>
 *   <li>POST /api/auth/logout   - encerra a sessão e apaga o cookie</li>
 * </ul>
 */
@Path("/api/auth")
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    public record Config(String googleClientId, boolean loginTeste) {
    }

    public record LoginGoogle(String credential) {
    }

    public record Cadastro(
            @NotBlank(message = "Informe o nome") @Size(max = 150) String nome,
            @NotBlank(message = "Informe o e-mail") @Email(message = "E-mail inválido") @Size(max = 150) String email,
            @NotBlank(message = "Informe a senha") @Size(min = 6, max = 72, message = "A senha deve ter de 6 a 72 caracteres") String senha) {
    }

    public record Login(
            @NotBlank(message = "Informe o e-mail") String email,
            @NotBlank(message = "Informe a senha") String senha) {
    }

    public record UsuarioDto(String email, String nome, String foto) {
        static UsuarioDto de(Usuario u) {
            return new UsuarioDto(u.email, u.nome, u.foto);
        }
    }

    @Inject
    GoogleTokenVerifier google;

    @Inject
    LoginService login;

    @Inject
    SessaoService sessoes;

    @Inject
    UsuarioLogado usuarioLogado;

    @ConfigProperty(name = "app.login-teste", defaultValue = "false")
    boolean loginTeste;

    @GET
    @Path("/config")
    public Config config() {
        return new Config(google.clientId().orElse(null), loginTeste);
    }

    @POST
    @Path("/cadastro")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response cadastro(@Valid Cadastro dados) {
        Usuario usuario = login.cadastrar(dados.nome(), dados.email(), dados.senha());
        return logado(usuario, Response.Status.CREATED);
    }

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response entrar(@Valid Login dados) {
        return logado(login.entrarComSenha(dados.email(), dados.senha()), Response.Status.OK);
    }

    @POST
    @Path("/google")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response google(LoginGoogle corpo) {
        var dados = google.verificar(corpo == null ? null : corpo.credential());
        return logado(login.entrar(dados.email(), dados.nome(), dados.foto()), Response.Status.OK);
    }

    @POST
    @Path("/teste")
    public Response teste() {
        if (!loginTeste) {
            throw ApiErro.excecao(Response.Status.NOT_FOUND, "O login de teste está desligado.");
        }
        return logado(login.entrar(UsuarioTeste.EMAIL, UsuarioTeste.NOME, null), Response.Status.OK);
    }

    @GET
    @Path("/me")
    public UsuarioDto me() {
        return UsuarioDto.de(Usuario.findById(usuarioLogado.id()));
    }

    @POST
    @Path("/logout")
    public Response logout(@Context HttpHeaders headers) {
        Cookie cookie = headers.getCookies().get(sessoes.nomeCookie());
        if (cookie != null) {
            sessoes.validar(cookie.getValue()).ifPresent(t -> sessoes.encerrar(t.jti()));
        }
        return Response.noContent().cookie(sessoes.cookieApagado()).build();
    }

    private Response logado(Usuario usuario, Response.Status status) {
        return Response.status(status)
                .cookie(sessoes.criar(usuario))   // Set-Cookie: extrato_jwt=<JWT>; HttpOnly; SameSite=Strict
                .entity(UsuarioDto.de(usuario))
                .build();
    }
}

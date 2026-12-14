package br.com.setrem.extrato.seguranca;

import br.com.setrem.extrato.recurso.ApiErro;
import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;

import java.util.Optional;
import java.util.Set;

/**
 * Roda antes de toda chamada à API. Lê o JWT do cookie httpOnly e o valida.
 * Se não houver JWT válido, responde 401 e o controller nem é executado.
 */
public class FiltroAutenticacao {

    /** Caminhos da API que podem ser chamados sem estar logado. */
    private static final Set<String> PUBLICOS = Set.of(
            "api/auth/config",
            "api/auth/login",
            "api/auth/cadastro",
            "api/auth/google",
            "api/auth/teste",
            "api/auth/logout");

    @Inject
    SessaoService sessoes;

    @Inject
    UsuarioLogado usuarioLogado;

    @ServerRequestFilter
    public Optional<Response> verificar(ContainerRequestContext ctx) {
        String caminho = ctx.getUriInfo().getPath();
        if (caminho.startsWith("/")) {
            caminho = caminho.substring(1);
        }
        if (!caminho.startsWith("api/") || PUBLICOS.contains(caminho)) {
            return Optional.empty();
        }

        Cookie cookie = ctx.getCookies().get(sessoes.nomeCookie());
        Optional<SessaoService.TokenValido> token = sessoes.validar(cookie == null ? null : cookie.getValue());
        if (token.isPresent()) {
            usuarioLogado.definir(token.get().usuarioId(), token.get().jti());
            return Optional.empty();
        }
        return Optional.of(ApiErro.resposta(Response.Status.UNAUTHORIZED,
                "Sua sessão expirou ou você não está logado. Entre novamente."));
    }
}

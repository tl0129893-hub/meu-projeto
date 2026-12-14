package br.com.setrem.extrato.recurso;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;

import java.io.IOException;
import java.io.InputStream;

/**
 * Entrega o site Angular.
 * <p>
 * O build do Angular (pasta frontend) é gerado em src/main/resources/META-INF/resources,
 * que o Quarkus serve como arquivos estáticos (JS, CSS...). As rotas do Angular
 * (/contas, /transacoes...) não existem como arquivo; quando o usuário recarrega a
 * página numa delas, devolvemos o index.html e o roteador do Angular abre a tela certa.
 */
@Path("/")
public class SiteResource {

    private static final String INDEX = "META-INF/resources/index.html";

    @GET
    public Response inicio() {
        return index();
    }

    @GET
    @Path("/{rota: login|inicio|contas|categorias|transacoes|transferencias|extrato}")
    public Response rotaDoAngular() {
        return index();
    }

    private Response index() {
        try (InputStream in = SiteResource.class.getClassLoader().getResourceAsStream(INDEX)) {
            if (in == null) {
                return Response.status(Response.Status.NOT_FOUND)
                        .type("text/plain; charset=UTF-8")
                        .entity("Site Angular não compilado. Rode: cd frontend && npm install && npm run build")
                        .build();
            }
            return Response.ok(in.readAllBytes())
                    .type("text/html; charset=UTF-8")
                    .header("Cache-Control", "no-cache")
                    .build();
        } catch (IOException e) {
            return Response.serverError().build();
        }
    }
}

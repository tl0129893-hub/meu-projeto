package br.com.setrem.extrato;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.Instant;
import java.util.Map;

/**
 * Imita o endpoint tokeninfo do Google, só nos testes.
 * Assim dá para testar o fluxo de login com Google sem internet e sem conta real.
 */
@Path("/fake-google/tokeninfo")
public class FakeGoogleTokeninfo {

    static final String CLIENT_ID = "cliente-de-teste.apps.googleusercontent.com";

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response tokeninfo(@QueryParam("id_token") String idToken) {
        String exp = String.valueOf(Instant.now().getEpochSecond() + 3600);
        return switch (idToken == null ? "" : idToken) {
            case "token-maria" -> Response.ok(Map.of(
                    "aud", CLIENT_ID, "iss", "https://accounts.google.com",
                    "email", "Maria.Teste@gmail.com", "email_verified", "true",
                    "name", "Maria Teste", "exp", exp)).build();
            case "token-joao" -> Response.ok(Map.of(
                    "aud", CLIENT_ID, "iss", "accounts.google.com",
                    "email", "joao.teste@gmail.com", "email_verified", "true",
                    "name", "João Teste", "exp", exp)).build();
            case "token-outro-app" -> Response.ok(Map.of(
                    "aud", "outro-app.apps.googleusercontent.com", "iss", "https://accounts.google.com",
                    "email", "maria.teste@gmail.com", "email_verified", "true", "exp", exp)).build();
            case "token-email-nao-verificado" -> Response.ok(Map.of(
                    "aud", CLIENT_ID, "iss", "https://accounts.google.com",
                    "email", "x@gmail.com", "email_verified", "false", "exp", exp)).build();
            default -> Response.status(400).entity(Map.of("error", "invalid_token")).build();
        };
    }
}

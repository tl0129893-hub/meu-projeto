package br.com.setrem.extrato.seguranca;

import br.com.setrem.extrato.recurso.ApiErro;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Confere o token (credential) que o botão "Fazer login com o Google" entrega ao site.
 * <p>
 * O próprio Google confere a assinatura e a validade no endpoint tokeninfo; aqui
 * conferimos se o token foi emitido para o NOSSO Client ID e se o e-mail é verificado.
 */
@ApplicationScoped
public class GoogleTokenVerifier {

    private static final Logger LOG = Logger.getLogger(GoogleTokenVerifier.class);
    private static final Set<String> EMISSORES = Set.of("accounts.google.com", "https://accounts.google.com");

    public record DadosGoogle(String email, String nome, String foto) {
    }

    @ConfigProperty(name = "app.google.client-id")
    Optional<String> clientId;

    @ConfigProperty(name = "app.google.tokeninfo-url", defaultValue = "https://oauth2.googleapis.com/tokeninfo")
    String tokeninfoUrl;

    @Inject
    ObjectMapper mapper;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public Optional<String> clientId() {
        return clientId.map(String::trim).filter(s -> !s.isEmpty());
    }

    public DadosGoogle verificar(String credencial) {
        String esperado = clientId().orElseThrow(() -> ApiErro.excecao(Response.Status.BAD_REQUEST,
                "O login com Google ainda não foi configurado (app.google.client-id)."));
        if (credencial == null || credencial.isBlank()) {
            throw ApiErro.excecao(Response.Status.BAD_REQUEST, "Token do Google não informado.");
        }

        Map<String, Object> dados = consultarGoogle(credencial);

        String aud = texto(dados.get("aud"));
        String iss = texto(dados.get("iss"));
        String email = texto(dados.get("email"));
        boolean emailVerificado = "true".equalsIgnoreCase(texto(dados.get("email_verified")));
        long exp = parseLong(texto(dados.get("exp")));

        if (!esperado.equals(aud)) {
            LOG.warnf("Token do Google emitido para outro Client ID: %s", aud);
            throw invalido();
        }
        if (!EMISSORES.contains(iss) || exp < Instant.now().getEpochSecond()) {
            throw invalido();
        }
        if (email == null || !emailVerificado) {
            throw ApiErro.excecao(Response.Status.UNAUTHORIZED, "A conta Google precisa ter um e-mail verificado.");
        }

        String nome = Optional.ofNullable(texto(dados.get("name"))).orElse(email);
        return new DadosGoogle(email.toLowerCase(), nome, texto(dados.get("picture")));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> consultarGoogle(String credencial) {
        URI uri = URI.create(tokeninfoUrl + "?id_token=" + URLEncoder.encode(credencial, StandardCharsets.UTF_8));
        HttpRequest req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(15)).GET().build();
        HttpResponse<String> resp;
        try {
            resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw ApiErro.excecao(Response.Status.BAD_GATEWAY, "Não foi possível falar com o Google.");
        } catch (Exception e) {
            LOG.warn("Falha ao consultar o Google", e);
            throw ApiErro.excecao(Response.Status.BAD_GATEWAY,
                    "Não foi possível falar com o Google. Verifique a internet.");
        }
        if (resp.statusCode() != 200) {
            throw invalido();
        }
        return mapper.readValue(resp.body(), Map.class);
    }

    private static RuntimeException invalido() {
        return ApiErro.excecao(Response.Status.UNAUTHORIZED, "Login do Google inválido ou expirado. Tente de novo.");
    }

    private static String texto(Object o) {
        return o == null ? null : o.toString();
    }

    private static long parseLong(String s) {
        try {
            return s == null ? 0 : Long.parseLong(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}

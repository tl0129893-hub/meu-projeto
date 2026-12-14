package br.com.setrem.extrato.seguranca;

import br.com.setrem.extrato.modelo.Sessao;
import br.com.setrem.extrato.modelo.Usuario;
import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.NewCookie;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Gera, valida e encerra os JWT de login.
 * <ul>
 *   <li>{@link #criar}: monta o JWT (assinado com a chave privada RSA) e o coloca num cookie httpOnly.</li>
 *   <li>{@link #validar}: confere assinatura, emissor e validade (chave pública) e se a sessão não foi encerrada.</li>
 *   <li>{@link #encerrar}: logout; o JWT para de valer imediatamente.</li>
 * </ul>
 */
@ApplicationScoped
public class SessaoService {

    public static final String EMISSOR = "extrato-app";

    /** Dados de quem enviou um JWT válido. */
    public record TokenValido(Long usuarioId, String jti) {
    }

    @Inject
    JWTParser parser;

    @ConfigProperty(name = "app.jwt.horas", defaultValue = "8")
    int horasValidade;

    @ConfigProperty(name = "app.jwt.cookie", defaultValue = "extrato_jwt")
    String nomeCookie;

    @ConfigProperty(name = "app.jwt.cookie-seguro", defaultValue = "false")
    boolean cookieSeguro;

    public String nomeCookie() {
        return nomeCookie;
    }

    /** Cria o JWT do usuário e devolve o cookie httpOnly que o carrega. */
    @Transactional
    public NewCookie criar(Usuario usuario) {
        // Aproveita para limpar sessões vencidas.
        Sessao.delete("expiraEm < ?1", LocalDateTime.now());

        Instant expira = Instant.now().plus(Duration.ofHours(horasValidade));
        String jti = UUID.randomUUID().toString();

        Sessao sessao = new Sessao();
        sessao.jti = jti;
        sessao.usuario = usuario;
        sessao.expiraEm = LocalDateTime.ofInstant(expira, ZoneId.systemDefault());
        sessao.persist();

        String jwt = Jwt.issuer(EMISSOR)
                .subject(String.valueOf(usuario.id))   // "sub": id do usuário
                .upn(usuario.email)
                .claim("nome", usuario.nome)
                .claim("jti", jti)
                .groups(Set.of("usuario"))
                .issuedAt(Instant.now())
                .expiresAt(expira)
                .sign();                               // usa smallrye.jwt.sign.key.location

        return cookie(jwt, (int) Duration.ofHours(horasValidade).toSeconds());
    }

    /** Cookie vazio com validade zero: faz o navegador apagar o JWT. */
    public NewCookie cookieApagado() {
        return cookie("", 0);
    }

    @Transactional
    public Optional<TokenValido> validar(String jwt) {
        if (jwt == null || jwt.isBlank()) {
            return Optional.empty();
        }
        JsonWebToken token;
        try {
            // Confere assinatura (chave pública), emissor (mp.jwt.verify.issuer) e expiração.
            token = parser.parse(jwt);
        } catch (ParseException e) {
            return Optional.empty();
        }
        Sessao sessao = Sessao.find("jti", token.getTokenID()).firstResult();
        if (sessao == null) {
            return Optional.empty(); // logout já feito
        }
        if (sessao.expiraEm.isBefore(LocalDateTime.now())) {
            sessao.delete();
            return Optional.empty();
        }
        return Optional.of(new TokenValido(Long.valueOf(token.getSubject()), sessao.jti));
    }

    @Transactional
    public void encerrar(String jti) {
        if (jti != null) {
            Sessao.delete("jti", jti);
        }
    }

    private NewCookie cookie(String valor, int segundos) {
        return new NewCookie.Builder(nomeCookie)
                .value(valor)
                .path("/")
                .maxAge(segundos)
                .httpOnly(true)                       // JavaScript não lê o cookie (protege contra XSS)
                .secure(cookieSeguro)                 // em produção com HTTPS: true
                .sameSite(NewCookie.SameSite.STRICT)  // não é enviado por outros sites (protege contra CSRF)
                .build();
    }
}

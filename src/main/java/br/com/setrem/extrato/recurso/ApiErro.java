package br.com.setrem.extrato.recurso;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Monta respostas de erro no formato {"mensagem": "..."}, que o site mostra para o usuário. */
public final class ApiErro {

    public record Corpo(String mensagem) {
    }

    private ApiErro() {
    }

    public static Response resposta(Response.Status status, String mensagem) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new Corpo(mensagem))
                .build();
    }

    public static WebApplicationException excecao(Response.Status status, String mensagem) {
        return new WebApplicationException(resposta(status, mensagem));
    }

    public static WebApplicationException naoEncontrado(String oQue) {
        return excecao(Response.Status.NOT_FOUND, oQue + " não encontrada.");
    }
}

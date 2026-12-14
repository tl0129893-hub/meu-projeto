package br.com.setrem.extrato.recurso;

import br.com.setrem.extrato.modelo.Transferencia;
import br.com.setrem.extrato.seguranca.UsuarioLogado;
import br.com.setrem.extrato.servico.TransferenciaService;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Transferências entre contas.
 * POST /api/transferencias {"contaOrigemId":1,"contaDestinoId":2,"valor":100.00,"data":"2026-12-10","descricao":"..."}
 */
@Path("/api/transferencias")
@Produces(MediaType.APPLICATION_JSON)
public class TransferenciaResource {

    public record TransferenciaInput(
            @NotNull(message = "Informe a conta de origem") Long contaOrigemId,
            @NotNull(message = "Informe a conta de destino") Long contaDestinoId,
            @NotNull(message = "Informe o valor") @Positive(message = "O valor deve ser maior que zero")
            @Digits(integer = 13, fraction = 2, message = "Use no máximo 2 casas decimais") BigDecimal valor,
            @NotNull(message = "Informe a data") LocalDate data,
            @Size(max = 120) String descricao) {
    }

    @Inject
    UsuarioLogado usuarioLogado;

    @Inject
    ContaResource contas;

    @Inject
    TransferenciaService servico;

    @GET
    public List<Transferencia> listar() {
        return Transferencia.list("usuario.id = ?1 order by data desc, id desc", usuarioLogado.id());
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Transactional
    public Response criar(@Valid TransferenciaInput dados) {
        Transferencia t = servico.transferir(usuarioLogado.referencia(),
                contas.encontrar(dados.contaOrigemId()), contas.encontrar(dados.contaDestinoId()),
                dados.valor(), dados.data(), dados.descricao());
        return Response.status(Response.Status.CREATED).entity(t).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response excluir(@PathParam("id") Long id) {
        servico.excluir(encontrar(id));
        return Response.noContent().build();
    }

    Transferencia encontrar(Long id) {
        Transferencia t = Transferencia.find("id = ?1 and usuario.id = ?2", id, usuarioLogado.id()).firstResult();
        if (t == null) {
            throw ApiErro.naoEncontrado("Transferência");
        }
        return t;
    }
}

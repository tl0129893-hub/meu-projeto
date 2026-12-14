package br.com.setrem.extrato.recurso;

import br.com.setrem.extrato.modelo.Categoria;
import br.com.setrem.extrato.modelo.Conta;
import br.com.setrem.extrato.modelo.TipoTransacao;
import br.com.setrem.extrato.modelo.Transacao;
import br.com.setrem.extrato.seguranca.UsuarioLogado;
import br.com.setrem.extrato.servico.TransferenciaService;
import io.quarkus.panache.common.Parameters;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * CRUD de transações (lançamentos).
 * GET aceita filtros opcionais: ?contaId=1&categoriaId=2&tipo=SAIDA&inicio=2026-11-01&fim=2026-11-30
 */
@Path("/api/transacoes")
@Produces(MediaType.APPLICATION_JSON)
public class TransacaoResource {

    /** O que o site envia para criar/editar um lançamento. */
    public record TransacaoInput(
            @NotNull(message = "Informe a data") LocalDate data,
            @NotBlank(message = "Informe a descrição") @Size(max = 120) String descricao,
            @NotNull(message = "Informe o valor") @Positive(message = "O valor deve ser maior que zero")
            @Digits(integer = 13, fraction = 2, message = "Use no máximo 2 casas decimais") BigDecimal valor,
            @NotNull(message = "Informe se é entrada ou saída") TipoTransacao tipo,
            @NotNull(message = "Informe a conta") Long contaId,
            Long categoriaId) {
    }

    @Inject
    UsuarioLogado usuarioLogado;

    @Inject
    ContaResource contas;

    @Inject
    CategoriaResource categorias;

    @Inject
    TransferenciaService transferencias;

    @GET
    public List<Transacao> listar(@QueryParam("contaId") Long contaId,
                                  @QueryParam("categoriaId") Long categoriaId,
                                  @QueryParam("tipo") TipoTransacao tipo,
                                  @QueryParam("inicio") LocalDate inicio,
                                  @QueryParam("fim") LocalDate fim) {
        StringBuilder q = new StringBuilder("usuario.id = :usuario");
        Parameters p = Parameters.with("usuario", usuarioLogado.id());
        if (contaId != null) {
            q.append(" and conta.id = :conta");
            p.and("conta", contaId);
        }
        if (categoriaId != null) {
            q.append(" and categoria.id = :categoria");
            p.and("categoria", categoriaId);
        }
        if (tipo != null) {
            q.append(" and tipo = :tipo");
            p.and("tipo", tipo);
        }
        if (inicio != null) {
            q.append(" and data >= :inicio");
            p.and("inicio", inicio);
        }
        if (fim != null) {
            q.append(" and data <= :fim");
            p.and("fim", fim);
        }
        q.append(" order by data, id");
        return Transacao.list(q.toString(), p);
    }

    @GET
    @Path("/{id}")
    public Transacao buscar(@PathParam("id") Long id) {
        return encontrar(id);
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Transactional
    public Response criar(@Valid TransacaoInput dados) {
        Transacao t = new Transacao();
        copiar(dados, t);
        t.usuario = usuarioLogado.referencia();
        t.persist();
        return Response.status(Response.Status.CREATED).entity(t).build();
    }

    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    @Path("/{id}")
    @Transactional
    public Transacao atualizar(@PathParam("id") Long id, @Valid TransacaoInput dados) {
        Transacao t = encontrar(id);
        if (t.transferencia != null) {
            throw ApiErro.excecao(Response.Status.CONFLICT,
                    "Este lançamento faz parte de uma transferência. Exclua a transferência e faça outra.");
        }
        copiar(dados, t);
        return t;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response excluir(@PathParam("id") Long id) {
        Transacao t = encontrar(id);
        if (t.transferencia != null) {
            // Excluir um lado da transferência exclui os dois, para o dinheiro não "sumir".
            transferencias.excluir(t.transferencia);
        } else {
            t.delete();
        }
        return Response.noContent().build();
    }

    private Transacao encontrar(Long id) {
        Transacao t = Transacao.find("id = ?1 and usuario.id = ?2", id, usuarioLogado.id()).firstResult();
        if (t == null) {
            throw ApiErro.naoEncontrado("Transação");
        }
        return t;
    }

    private void copiar(TransacaoInput dados, Transacao t) {
        Conta conta = contas.encontrar(dados.contaId());
        Categoria categoria = dados.categoriaId() == null ? null : categorias.encontrar(dados.categoriaId());
        t.data = dados.data();
        t.descricao = dados.descricao().trim();
        t.valor = dados.valor();
        t.tipo = dados.tipo();
        t.conta = conta;
        t.categoria = categoria;
    }
}

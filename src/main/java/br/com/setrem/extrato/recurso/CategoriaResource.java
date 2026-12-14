package br.com.setrem.extrato.recurso;

import br.com.setrem.extrato.modelo.Categoria;
import br.com.setrem.extrato.modelo.Transacao;
import br.com.setrem.extrato.seguranca.UsuarioLogado;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

/** CRUD de categorias (GET, POST, PUT e DELETE), sempre do usuário logado. */
@Path("/api/categorias")
@Produces(MediaType.APPLICATION_JSON)
public class CategoriaResource {

    @Inject
    UsuarioLogado usuarioLogado;

    @GET
    public List<Categoria> listar() {
        return Categoria.list("usuario.id = ?1 order by nome", usuarioLogado.id());
    }

    @GET
    @Path("/{id}")
    public Categoria buscar(@PathParam("id") Long id) {
        return encontrar(id);
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Transactional
    public Response criar(@Valid Categoria dados) {
        verificarNomeLivre(dados.nome, null);
        Categoria categoria = new Categoria();
        categoria.nome = dados.nome.trim();
        categoria.cor = dados.cor;
        categoria.usuario = usuarioLogado.referencia();
        categoria.persist();
        return Response.status(Response.Status.CREATED).entity(categoria).build();
    }

    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    @Path("/{id}")
    @Transactional
    public Categoria atualizar(@PathParam("id") Long id, @Valid Categoria dados) {
        Categoria categoria = encontrar(id);
        verificarNomeLivre(dados.nome, id);
        categoria.nome = dados.nome.trim();
        categoria.cor = dados.cor;
        return categoria;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response excluir(@PathParam("id") Long id) {
        Categoria categoria = encontrar(id);
        long usos = Transacao.count("categoria.id", id);
        if (usos > 0) {
            throw ApiErro.excecao(Response.Status.CONFLICT,
                    "Esta categoria está em " + usos + " lançamento(s). Troque a categoria deles antes de excluir.");
        }
        categoria.delete();
        return Response.noContent().build();
    }

    Categoria encontrar(Long id) {
        Categoria categoria = Categoria.find("id = ?1 and usuario.id = ?2", id, usuarioLogado.id()).firstResult();
        if (categoria == null) {
            throw ApiErro.naoEncontrado("Categoria");
        }
        return categoria;
    }

    private void verificarNomeLivre(String nome, Long idAtual) {
        Categoria outra = Categoria.find("usuario.id = ?1 and lower(nome) = ?2",
                usuarioLogado.id(), nome.trim().toLowerCase()).firstResult();
        if (outra != null && !outra.id.equals(idAtual)) {
            throw ApiErro.excecao(Response.Status.CONFLICT, "Já existe uma categoria com esse nome.");
        }
    }
}

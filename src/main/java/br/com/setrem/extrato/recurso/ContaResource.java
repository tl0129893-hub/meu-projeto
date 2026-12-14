package br.com.setrem.extrato.recurso;

import br.com.setrem.extrato.modelo.Conta;
import br.com.setrem.extrato.modelo.Transacao;
import br.com.setrem.extrato.seguranca.UsuarioLogado;
import br.com.setrem.extrato.servico.SaldoService;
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

import java.math.BigDecimal;
import java.util.List;

/** CRUD de contas bancárias. A listagem já traz o saldo atual de cada conta. */
@Path("/api/contas")
@Produces(MediaType.APPLICATION_JSON)
public class ContaResource {

    /** Conta com o saldo calculado, para exibir no site. */
    public record ContaComSaldo(Long id, String nome, String banco, String agencia, String numero,
                                BigDecimal saldoInicial, BigDecimal saldoAtual) {
    }

    @Inject
    UsuarioLogado usuarioLogado;

    @Inject
    SaldoService saldos;

    @GET
    public List<ContaComSaldo> listar() {
        List<Conta> contas = Conta.list("usuario.id = ?1 order by nome", usuarioLogado.id());
        return contas.stream().map(this::comSaldo).toList();
    }

    @GET
    @Path("/{id}")
    public ContaComSaldo buscar(@PathParam("id") Long id) {
        return comSaldo(encontrar(id));
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Transactional
    public Response criar(@Valid Conta dados) {
        Conta conta = new Conta();
        copiar(dados, conta);
        conta.usuario = usuarioLogado.referencia();
        conta.persist();
        return Response.status(Response.Status.CREATED).entity(comSaldo(conta)).build();
    }

    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    @Path("/{id}")
    @Transactional
    public ContaComSaldo atualizar(@PathParam("id") Long id, @Valid Conta dados) {
        Conta conta = encontrar(id);
        copiar(dados, conta);
        return comSaldo(conta);
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response excluir(@PathParam("id") Long id) {
        Conta conta = encontrar(id);
        long lancamentos = Transacao.count("conta.id", id);
        if (lancamentos > 0) {
            throw ApiErro.excecao(Response.Status.CONFLICT,
                    "Esta conta tem " + lancamentos + " lançamento(s). Exclua os lançamentos antes.");
        }
        conta.delete();
        return Response.noContent().build();
    }

    Conta encontrar(Long id) {
        Conta conta = Conta.find("id = ?1 and usuario.id = ?2", id, usuarioLogado.id()).firstResult();
        if (conta == null) {
            throw ApiErro.naoEncontrado("Conta");
        }
        return conta;
    }

    private static void copiar(Conta origem, Conta destino) {
        destino.nome = origem.nome.trim();
        destino.banco = origem.banco;
        destino.agencia = origem.agencia;
        destino.numero = origem.numero;
        destino.saldoInicial = origem.saldoInicial;
    }

    private ContaComSaldo comSaldo(Conta c) {
        return new ContaComSaldo(c.id, c.nome, c.banco, c.agencia, c.numero, c.saldoInicial, saldos.saldoAtual(c));
    }
}

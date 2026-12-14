package br.com.setrem.extrato.recurso;

import br.com.setrem.extrato.modelo.TipoTransacao;
import br.com.setrem.extrato.modelo.Transacao;
import br.com.setrem.extrato.seguranca.UsuarioLogado;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Dados da tela inicial: saldo de cada conta, saldo geral (soma de todas)
 * e entradas/saídas do mês atual (sem contar transferências entre as próprias contas).
 * GET /api/resumo
 */
@Path("/api/resumo")
@Produces(MediaType.APPLICATION_JSON)
public class ResumoResource {

    public record Resumo(List<ContaResource.ContaComSaldo> contas, BigDecimal saldoGeral,
                         LocalDate inicioMes, BigDecimal entradasMes, BigDecimal saidasMes) {
    }

    @Inject
    UsuarioLogado usuarioLogado;

    @Inject
    ContaResource contaResource;

    @GET
    public Resumo resumo() {
        List<ContaResource.ContaComSaldo> contas = contaResource.listar();
        BigDecimal saldoGeral = contas.stream()
                .map(ContaResource.ContaComSaldo::saldoAtual)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDate inicio = LocalDate.now().withDayOfMonth(1);
        LocalDate fim = inicio.withDayOfMonth(inicio.lengthOfMonth());
        return new Resumo(contas, saldoGeral, inicio,
                somaMes(TipoTransacao.ENTRADA, inicio, fim), somaMes(TipoTransacao.SAIDA, inicio, fim));
    }

    private BigDecimal somaMes(TipoTransacao tipo, LocalDate inicio, LocalDate fim) {
        BigDecimal soma = Transacao.getEntityManager().createQuery(
                        "select sum(t.valor) from Transacao t where t.usuario.id = :u and t.tipo = :tipo"
                                + " and t.transferencia is null and t.data between :ini and :fim", BigDecimal.class)
                .setParameter("u", usuarioLogado.id())
                .setParameter("tipo", tipo)
                .setParameter("ini", inicio)
                .setParameter("fim", fim)
                .getSingleResult();
        return soma == null ? BigDecimal.ZERO : soma;
    }
}

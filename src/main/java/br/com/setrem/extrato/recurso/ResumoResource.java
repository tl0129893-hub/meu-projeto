package br.com.setrem.extrato.recurso;

import br.com.setrem.extrato.modelo.Conta;
import br.com.setrem.extrato.modelo.TipoTransacao;
import br.com.setrem.extrato.modelo.Transacao;
import br.com.setrem.extrato.seguranca.UsuarioLogado;
import br.com.setrem.extrato.servico.SaldoService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Dados da tela inicial: saldo de cada conta, saldo geral (soma de todas),
 * entradas/saídas do mês escolhido comparadas com o mês anterior, e o histórico
 * dos últimos 6 meses para o gráfico. Transferências entre as próprias contas
 * não contam como entrada nem saída.
 * GET /api/resumo?mes=2026-12  (sem "mes" = mês atual)
 */
@Path("/api/resumo")
@Produces(MediaType.APPLICATION_JSON)
public class ResumoResource {

    static final int MESES_NO_GRAFICO = 6;

    public record Mes(String mes, BigDecimal entradas, BigDecimal saidas) {
    }

    public record Resumo(List<ContaResource.ContaComSaldo> contas,
                         BigDecimal saldoGeral,
                         BigDecimal saldoGeralInicioMes,
                         BigDecimal saldoGeralFimMes,
                         String mes,
                         LocalDate inicioMes,
                         BigDecimal entradasMes,
                         BigDecimal saidasMes,
                         BigDecimal entradasMesAnterior,
                         BigDecimal saidasMesAnterior,
                         List<Mes> historico) {
    }

    @Inject
    UsuarioLogado usuarioLogado;

    @Inject
    ContaResource contaResource;

    @Inject
    SaldoService saldos;

    @GET
    public Resumo resumo(@QueryParam("mes") String mesParam) {
        YearMonth mes = lerMes(mesParam);

        List<ContaResource.ContaComSaldo> contas = contaResource.listar();
        BigDecimal saldoGeral = contas.stream()
                .map(ContaResource.ContaComSaldo::saldoAtual)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Saldo geral no começo e no fim do mês escolhido: a tela compara os dois.
        LocalDate inicio = mes.atDay(1);
        List<Conta> entidades = Conta.list("usuario.id", usuarioLogado.id());
        BigDecimal saldoInicioMes = saldoGeralAntesDe(entidades, inicio);
        BigDecimal saldoFimMes = saldoGeralAntesDe(entidades, mes.plusMonths(1).atDay(1));

        List<Mes> historico = new ArrayList<>(MESES_NO_GRAFICO);
        for (int i = MESES_NO_GRAFICO - 1; i >= 0; i--) {
            YearMonth m = mes.minusMonths(i);
            historico.add(new Mes(m.toString(), soma(TipoTransacao.ENTRADA, m), soma(TipoTransacao.SAIDA, m)));
        }
        Mes atual = historico.get(historico.size() - 1);
        Mes anterior = historico.get(historico.size() - 2);

        return new Resumo(contas, saldoGeral, saldoInicioMes, saldoFimMes, mes.toString(), inicio,
                atual.entradas(), atual.saidas(), anterior.entradas(), anterior.saidas(), historico);
    }

    private BigDecimal saldoGeralAntesDe(List<Conta> contas, LocalDate data) {
        return contas.stream().map(c -> saldos.saldoAntesDe(c, data)).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static YearMonth lerMes(String mes) {
        if (mes == null || mes.isBlank()) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(mes);
        } catch (DateTimeParseException e) {
            throw ApiErro.excecao(Response.Status.BAD_REQUEST, "Mês inválido. Use o formato AAAA-MM.");
        }
    }

    private BigDecimal soma(TipoTransacao tipo, YearMonth mes) {
        BigDecimal soma = Transacao.getEntityManager().createQuery(
                        "select sum(t.valor) from Transacao t where t.usuario.id = :u and t.tipo = :tipo"
                                + " and t.transferencia is null and t.data between :ini and :fim", BigDecimal.class)
                .setParameter("u", usuarioLogado.id())
                .setParameter("tipo", tipo)
                .setParameter("ini", mes.atDay(1))
                .setParameter("fim", mes.atEndOfMonth())
                .getSingleResult();
        return soma == null ? BigDecimal.ZERO : soma;
    }
}

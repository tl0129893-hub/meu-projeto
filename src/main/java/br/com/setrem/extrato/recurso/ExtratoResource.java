package br.com.setrem.extrato.recurso;

import br.com.setrem.extrato.modelo.Categoria;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Extrato de uma conta num período, como o do banco: saldo anterior,
 * cada lançamento com o saldo após ele, totais e saldo final.
 * GET /api/extrato?contaId=1&inicio=2026-11-01&fim=2026-11-30
 */
@Path("/api/extrato")
@Produces(MediaType.APPLICATION_JSON)
public class ExtratoResource {

    public record Linha(Long id, LocalDate data, String descricao, Categoria categoria,
                        TipoTransacao tipo, BigDecimal valor, BigDecimal saldo, Long transferenciaId) {
    }

    public record Extrato(ContaResource.ContaComSaldo conta, LocalDate inicio, LocalDate fim,
                          BigDecimal saldoAnterior, BigDecimal totalEntradas, BigDecimal totalSaidas,
                          BigDecimal saldoFinal, List<Linha> lancamentos) {
    }

    @Inject
    UsuarioLogado usuarioLogado;

    @Inject
    ContaResource contas;

    @Inject
    SaldoService saldos;

    @GET
    public Extrato extrato(@QueryParam("contaId") Long contaId,
                           @QueryParam("inicio") LocalDate inicio,
                           @QueryParam("fim") LocalDate fim) {
        if (contaId == null) {
            throw ApiErro.excecao(Response.Status.BAD_REQUEST, "Informe a conta (contaId).");
        }
        LocalDate hoje = LocalDate.now();
        if (inicio == null) {
            inicio = hoje.withDayOfMonth(1);
        }
        if (fim == null) {
            fim = inicio.withDayOfMonth(inicio.lengthOfMonth());
        }
        if (fim.isBefore(inicio)) {
            throw ApiErro.excecao(Response.Status.BAD_REQUEST, "A data final é anterior à inicial.");
        }

        Conta conta = contas.encontrar(contaId);
        BigDecimal saldoAnterior = saldos.saldoAntesDe(conta, inicio);

        List<Transacao> transacoes = Transacao.list(
                "conta.id = ?1 and data >= ?2 and data <= ?3 order by data, id", conta.id, inicio, fim);

        BigDecimal saldo = saldoAnterior;
        BigDecimal entradas = BigDecimal.ZERO;
        BigDecimal saidas = BigDecimal.ZERO;
        List<Linha> linhas = new ArrayList<>(transacoes.size());
        for (Transacao t : transacoes) {
            saldo = saldo.add(t.valorComSinal());
            if (t.tipo == TipoTransacao.ENTRADA) {
                entradas = entradas.add(t.valor);
            } else {
                saidas = saidas.add(t.valor);
            }
            linhas.add(new Linha(t.id, t.data, t.descricao, t.categoria, t.tipo, t.valor, saldo, t.getTransferenciaId()));
        }

        var contaComSaldo = new ContaResource.ContaComSaldo(conta.id, conta.nome, conta.banco, conta.agencia,
                conta.numero, conta.saldoInicial, saldos.saldoAtual(conta));
        return new Extrato(contaComSaldo, inicio, fim, saldoAnterior, entradas, saidas, saldo, linhas);
    }
}

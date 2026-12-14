package br.com.setrem.extrato.servico;

import br.com.setrem.extrato.modelo.Conta;
import br.com.setrem.extrato.modelo.TipoTransacao;
import br.com.setrem.extrato.modelo.Transacao;
import jakarta.enterprise.context.ApplicationScoped;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Calcula saldos de conta a partir do saldo inicial e das transações. */
@ApplicationScoped
public class SaldoService {

    /** Saldo da conta considerando todos os lançamentos. */
    public BigDecimal saldoAtual(Conta conta) {
        return saldoAntesDe(conta, null);
    }

    /** Saldo no começo do dia {@code data} (lançamentos com data anterior). Null = todos. */
    public BigDecimal saldoAntesDe(Conta conta, LocalDate data) {
        return conta.saldoInicial
                .add(soma(conta.id, TipoTransacao.ENTRADA, data))
                .subtract(soma(conta.id, TipoTransacao.SAIDA, data));
    }

    private BigDecimal soma(Long contaId, TipoTransacao tipo, LocalDate antesDe) {
        String jpql = "select sum(t.valor) from Transacao t where t.conta.id = :conta and t.tipo = :tipo"
                + (antesDe != null ? " and t.data < :antes" : "");
        var query = Transacao.getEntityManager().createQuery(jpql, BigDecimal.class)
                .setParameter("conta", contaId)
                .setParameter("tipo", tipo);
        if (antesDe != null) {
            query.setParameter("antes", antesDe);
        }
        BigDecimal resultado = query.getSingleResult();
        return resultado == null ? BigDecimal.ZERO : resultado;
    }
}

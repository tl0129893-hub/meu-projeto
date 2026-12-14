package br.com.setrem.extrato.servico;

import br.com.setrem.extrato.modelo.Conta;
import br.com.setrem.extrato.modelo.TipoTransacao;
import br.com.setrem.extrato.modelo.Transacao;
import br.com.setrem.extrato.modelo.Transferencia;
import br.com.setrem.extrato.modelo.Usuario;
import br.com.setrem.extrato.recurso.ApiErro;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Regras da transferência entre contas: cria e exclui as duas transações juntas. */
@ApplicationScoped
public class TransferenciaService {

    @Transactional(Transactional.TxType.MANDATORY)
    public Transferencia transferir(Usuario usuario, Conta origem, Conta destino, BigDecimal valor,
                                    LocalDate data, String descricao) {
        if (origem.id.equals(destino.id)) {
            throw ApiErro.excecao(Response.Status.BAD_REQUEST, "A conta de origem e a de destino devem ser diferentes.");
        }

        Transferencia t = new Transferencia();
        t.usuario = usuario;
        t.origem = origem;
        t.destino = destino;
        t.valor = valor;
        t.data = data;
        String informada = (descricao == null || descricao.isBlank()) ? null : descricao.trim();
        t.descricao = limitar(informada != null ? informada : "Transferência " + origem.nome + " → " + destino.nome);
        t.persist();

        // Uma saída na origem e uma entrada no destino, com o mesmo valor e data.
        lancamento(t, origem, TipoTransacao.SAIDA, informada != null
                ? informada + " (para " + destino.nome + ")" : "Transferência para " + destino.nome);
        lancamento(t, destino, TipoTransacao.ENTRADA, informada != null
                ? informada + " (de " + origem.nome + ")" : "Transferência de " + origem.nome);
        return t;
    }

    @Transactional(Transactional.TxType.MANDATORY)
    public void excluir(Transferencia t) {
        // Exclui as duas transações (saída e entrada) e depois a transferência.
        Transacao.<Transacao>list("transferencia", t).forEach(Transacao::delete);
        t.delete();
    }

    private void lancamento(Transferencia t, Conta conta, TipoTransacao tipo, String descricao) {
        Transacao lanc = new Transacao();
        lanc.usuario = t.usuario;
        lanc.transferencia = t;
        lanc.conta = conta;
        lanc.tipo = tipo;
        lanc.valor = t.valor;
        lanc.data = t.data;
        lanc.descricao = limitar(descricao);
        lanc.persist();
    }

    /** A coluna descricao tem 120 caracteres. */
    private static String limitar(String s) {
        return s.length() <= 120 ? s : s.substring(0, 120);
    }
}

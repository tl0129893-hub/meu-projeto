package br.com.setrem.extrato.servico;

import br.com.setrem.extrato.modelo.Categoria;
import br.com.setrem.extrato.modelo.Conta;
import br.com.setrem.extrato.modelo.TipoTransacao;
import br.com.setrem.extrato.modelo.Transacao;
import br.com.setrem.extrato.modelo.Usuario;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Cria categorias, contas e uns 3 meses de lançamentos fictícios para um usuário novo,
 * para o extrato já aparecer preenchido no primeiro acesso. Nomes de lojas e empresas são inventados.
 */
@ApplicationScoped
public class DadosExemplo {

    private static final String[][] CATEGORIAS = {
            {"Salário", "#2e7d32"},
            {"Mercado", "#f9a825"},
            {"Alimentação", "#ef6c00"},
            {"Transporte", "#1565c0"},
            {"Moradia", "#6a1b9a"},
            {"Contas da casa", "#00838f"},
            {"Saúde", "#c62828"},
            {"Lazer", "#ad1457"},
            {"Compras", "#5d4037"},
            {"Educação", "#283593"},
            {"PIX e transferências", "#546e7a"},
            {"Investimentos", "#00695c"},
    };

    @Inject
    TransferenciaService transferencias;

    private Random rnd;
    private Usuario usuario;
    private Map<String, Categoria> cat;

    @Transactional(Transactional.TxType.MANDATORY)
    public synchronized void criarPara(Usuario usuario) {
        this.usuario = usuario;
        this.rnd = new Random(usuario.email.hashCode());
        this.cat = new HashMap<>();

        for (String[] c : CATEGORIAS) {
            Categoria categoria = new Categoria();
            categoria.nome = c[0];
            categoria.cor = c[1];
            categoria.usuario = usuario;
            categoria.persist();
            cat.put(c[0], categoria);
        }

        Conta corrente = conta("Conta Corrente", "12345-6", "1850.00");
        Conta poupanca = conta("Poupança", "12345-6/500", "3000.00");

        LocalDate hoje = LocalDate.now();
        LocalDate mes = hoje.minusMonths(3).withDayOfMonth(1);
        while (!mes.isAfter(hoje)) {
            gerarMes(mes, hoje, corrente, poupanca);
            mes = mes.plusMonths(1);
        }
    }

    private void gerarMes(LocalDate mes, LocalDate hoje, Conta corrente, Conta poupanca) {
        int dias = mes.lengthOfMonth();

        // Lançamentos fixos do mês
        add(corrente, mes, 5, "Salário - Empresa Exemplo Ltda", "Salário", TipoTransacao.ENTRADA, 3850.00, hoje);
        add(corrente, mes, 6, "PIX enviado - Aluguel apartamento", "Moradia", TipoTransacao.SAIDA, 1150.00, hoje);
        LocalDate dia7 = mes.withDayOfMonth(7);
        if (!dia7.isAfter(hoje)) {
            transferencias.transferir(usuario, corrente, poupanca, new BigDecimal("300.00"), dia7, "Guardar na poupança");
        }
        add(poupanca, mes, 1, "Rendimento poupança", "Investimentos", TipoTransacao.ENTRADA, entre(14, 22), hoje);
        add(corrente, mes, 10, "Débito automático - Energia elétrica", "Contas da casa", TipoTransacao.SAIDA, entre(130, 210), hoje);
        add(corrente, mes, 12, "Débito automático - Água e esgoto", "Contas da casa", TipoTransacao.SAIDA, entre(55, 90), hoje);
        add(corrente, mes, 15, "Internet fibra 500MB", "Contas da casa", TipoTransacao.SAIDA, 99.90, hoje);
        add(corrente, mes, 15, "Plano de celular", "Contas da casa", TipoTransacao.SAIDA, 49.90, hoje);
        add(corrente, mes, 20, "Mensalidade faculdade", "Educação", TipoTransacao.SAIDA, 420.00, hoje);
        add(corrente, mes, 22, "Assinatura streaming", "Lazer", TipoTransacao.SAIDA, 39.90, hoje);

        // Gastos do dia a dia, em dias aleatórios
        variavel(corrente, mes, dias, hoje, 4, "Mercado", 70, 320,
                "Compra cartão - Supermercado Bom Preço", "Compra cartão - Mercado Central",
                "Compra cartão - Atacadão do Bairro");
        variavel(corrente, mes, dias, hoje, 6, "Alimentação", 12, 85,
                "Compra cartão - Padaria Pão Quente", "Compra cartão - Restaurante Sabor Caseiro",
                "Compra cartão - Lanchonete da Esquina", "Pedido app de delivery");
        variavel(corrente, mes, dias, hoje, 4, "Transporte", 15, 230,
                "Compra cartão - Posto Avenida (combustível)", "Corrida app de transporte",
                "Recarga cartão ônibus");
        variavel(corrente, mes, dias, hoje, 1, "Saúde", 20, 140,
                "Compra cartão - Farmácia Popular do Centro", "Consulta - Clínica Vida");
        variavel(corrente, mes, dias, hoje, 2, "Lazer", 25, 120,
                "Compra cartão - Cinema Shopping", "Compra cartão - Bar e Petiscaria");
        variavel(corrente, mes, dias, hoje, 1, "Compras", 50, 280,
                "Compra online - Loja Virtual Exemplo", "Compra cartão - Loja de Roupas Moda Sul");
        if (rnd.nextBoolean()) {
            add(corrente, mes, 1 + rnd.nextInt(dias), "PIX recebido - Fulano de Tal", "PIX e transferências",
                    TipoTransacao.ENTRADA, entre(40, 250), hoje);
        }
    }

    private void variavel(Conta conta, LocalDate mes, int dias, LocalDate hoje, int quantos, String categoria,
                          double min, double max, String... descricoes) {
        for (int i = 0; i < quantos; i++) {
            String descricao = descricoes[rnd.nextInt(descricoes.length)];
            add(conta, mes, 1 + rnd.nextInt(dias), descricao, categoria, TipoTransacao.SAIDA, entre(min, max), hoje);
        }
    }

    private void add(Conta conta, LocalDate mes, int dia, String descricao, String categoria,
                     TipoTransacao tipo, double valor, LocalDate hoje) {
        LocalDate data = mes.withDayOfMonth(Math.min(dia, mes.lengthOfMonth()));
        if (data.isAfter(hoje)) {
            return; // não cria lançamentos no futuro
        }
        Transacao t = new Transacao();
        t.conta = conta;
        t.data = data;
        t.descricao = descricao;
        t.categoria = cat.get(categoria);
        t.tipo = tipo;
        t.valor = BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP);
        t.usuario = usuario;
        t.persist();
    }

    private Conta conta(String nome, String numero, String saldoInicial) {
        Conta c = new Conta();
        c.nome = nome;
        c.banco = "Banco Exemplo S.A.";
        c.agencia = "0001";
        c.numero = numero;
        c.saldoInicial = new BigDecimal(saldoInicial);
        c.usuario = usuario;
        c.persist();
        return c;
    }

    private double entre(double min, double max) {
        return min + rnd.nextDouble() * (max - min);
    }
}

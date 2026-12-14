package br.com.setrem.extrato;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.config.JsonConfig;
import io.restassured.path.json.JsonPath;
import io.restassured.path.json.config.JsonPathConfig;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testa a API de ponta a ponta: login, extrato, CRUDs e isolamento entre usuários. */
@QuarkusTest
class ExtratoApiTest {

    @BeforeAll
    static void configurarNumeros() {
        // Lê os números do JSON como BigDecimal para comparar valores em reais sem erro de arredondamento.
        RestAssured.config = RestAssured.config().jsonConfig(
                JsonConfig.jsonConfig().numberReturnType(JsonPathConfig.NumberReturnType.BIG_DECIMAL));
    }

    // ---------------------------------------------------------------- utilitários

    private static final String COOKIE = "extrato_jwt";

    /** Faz login com o Google falso e devolve o JWT que veio no cookie. */
    private static String loginGoogle(String tokenGoogle) {
        return given().contentType("application/json").body(Map.of("credential", tokenGoogle))
                .post("/api/auth/google")
                .then().statusCode(200).extract().cookie(COOKIE);
    }

    private static String loginTeste() {
        return given().post("/api/auth/teste").then().statusCode(200).extract().cookie(COOKIE);
    }

    /** Requisição enviando o JWT no cookie, como o navegador faz. */
    private static RequestSpecification como(String jwt) {
        return given().contentType("application/json").cookie(COOKIE, jwt);
    }

    private static long criar(String token, String caminho, Object corpo) {
        return como(token).body(corpo).post(caminho)
                .then().statusCode(201).extract().jsonPath().getObject("id", BigDecimal.class).longValue();
    }

    private static BigDecimal saldoAtual(String token, long contaId) {
        return como(token).get("/api/contas/" + contaId).then().statusCode(200)
                .extract().jsonPath().getObject("saldoAtual", BigDecimal.class);
    }

    private static void assertValor(String esperado, BigDecimal atual) {
        assertEquals(0, new BigDecimal(esperado).compareTo(atual), "esperado " + esperado + " mas veio " + atual);
    }

    // ---------------------------------------------------------------- site e acesso

    @Test
    void arquivosDeConfiguracaoEChavesNaoSaoPublicos() {
        given().get("/application.properties").then().statusCode(404);
        given().get("/privateKey.pem").then().statusCode(404);
        given().get("/publicKey.pem").then().statusCode(404);
    }

    @Test
    void chamadasSemCorpoFuncionamSemContentType() {
        // O navegador não manda Content-Type em logout e exclusões, que não têm corpo.
        String jwt = loginTeste();
        long categoria = criar(jwt, "/api/categorias", Map.of("nome", "Sem content-type"));
        given().cookie(COOKIE, jwt).delete("/api/categorias/" + categoria).then().statusCode(204);
        given().cookie(COOKIE, jwt).post("/api/auth/logout").then().statusCode(204);
    }

    @Test
    void apiSemLoginRetorna401() {
        given().get("/api/transacoes").then().statusCode(401).body("mensagem", notNullValue());
        given().get("/api/extrato?contaId=1").then().statusCode(401);
        given().get("/api/resumo").then().statusCode(401);
        given().cookie(COOKIE, "jwt-falsificado").get("/api/contas").then().statusCode(401);
        // O JWT só vale no cookie: no cabeçalho Authorization não é aceito
        String jwt = loginTeste();
        given().header("Authorization", "Bearer " + jwt).get("/api/contas").then().statusCode(401);
    }

    @Test
    void usuarioDeTesteEntraComEmailESenha() {
        given().contentType("application/json")
                .body(Map.of("email", "teste@extrato.local", "senha", "teste123"))
                .post("/api/auth/login").then().statusCode(200)
                .body("email", equalTo("teste@extrato.local"))
                .cookie(COOKIE);
        given().contentType("application/json")
                .body(Map.of("email", "teste@extrato.local", "senha", "errada"))
                .post("/api/auth/login").then().statusCode(401);
    }

    @Test
    void loginDevolveJwtEmCookieHttpOnly() {
        var resp = given().post("/api/auth/teste").then().statusCode(200)
                .body("email", equalTo("teste@extrato.local"))
                .body("$", not(hasKey("token")))   // o JWT não vem no corpo, só no cookie
                .extract().response();
        var cookie = resp.detailedCookie(COOKIE);
        assertTrue(cookie.isHttpOnly(), "cookie deve ser httpOnly");
        assertEquals("Strict", cookie.getSameSite());
        assertEquals("/", cookie.getPath());
        // Um JWT tem 3 partes separadas por ponto: cabeçalho.dados.assinatura
        assertEquals(3, cookie.getValue().split("\\.").length);
    }

    @Test
    void configEhPublica() {
        given().get("/api/auth/config").then().statusCode(200)
                .body("googleClientId", equalTo(FakeGoogleTokeninfo.CLIENT_ID))
                .body("loginTeste", equalTo(true));
    }

    // ---------------------------------------------------------------- login

    @Test
    void loginGoogleCriaUsuarioComDadosDeExemplo() {
        String token = loginGoogle("token-maria");

        como(token).get("/api/auth/me").then().statusCode(200)
                .body("email", equalTo("maria.teste@gmail.com"))
                .body("nome", equalTo("Maria Teste"));
        como(token).get("/api/contas").then().statusCode(200).body("size()", equalTo(2));
        como(token).get("/api/categorias").then().statusCode(200).body("size()", equalTo(12));

        // Entrar de novo não duplica os dados de exemplo
        String token2 = loginGoogle("token-maria");
        como(token2).get("/api/contas").then().body("size()", equalTo(2));
    }

    @Test
    void loginGoogleRecusaTokensInvalidos() {
        given().contentType("application/json").body(Map.of("credential", "token-falsificado"))
                .post("/api/auth/google").then().statusCode(401);
        given().contentType("application/json").body(Map.of("credential", "token-outro-app"))
                .post("/api/auth/google").then().statusCode(401);
        given().contentType("application/json").body(Map.of("credential", "token-email-nao-verificado"))
                .post("/api/auth/google").then().statusCode(401);
        given().contentType("application/json").body(Map.of("credential", ""))
                .post("/api/auth/google").then().statusCode(400);
    }

    @Test
    void logoutInvalidaOJwtEApagaOCookie() {
        String jwt = loginTeste();
        como(jwt).get("/api/auth/me").then().statusCode(200);

        var cookie = como(jwt).post("/api/auth/logout").then().statusCode(204).extract().detailedCookie(COOKIE);
        assertEquals(0, cookie.getMaxAge(), "o cookie deve ser apagado");
        // Mesmo guardando o JWT antigo, ele não vale mais
        como(jwt).get("/api/auth/me").then().statusCode(401);
    }

    @Test
    void cadastroELoginComSenha() {
        given().contentType("application/json")
                .body(Map.of("nome", "Ana", "email", "Ana@Exemplo.com", "senha", "segredo123"))
                .post("/api/auth/cadastro").then().statusCode(201).cookie(COOKIE, notNullValue())
                .body("email", equalTo("ana@exemplo.com"));
        // e-mail repetido
        given().contentType("application/json")
                .body(Map.of("nome", "Ana 2", "email", "ana@exemplo.com", "senha", "outrasenha"))
                .post("/api/auth/cadastro").then().statusCode(409);
        // senha curta e e-mail inválido
        given().contentType("application/json").body(Map.of("nome", "X", "email", "x@x.com", "senha", "123"))
                .post("/api/auth/cadastro").then().statusCode(400).body("mensagem", containsString("6"));
        given().contentType("application/json").body(Map.of("nome", "X", "email", "nao-e-email", "senha", "123456"))
                .post("/api/auth/cadastro").then().statusCode(400);

        given().contentType("application/json").body(Map.of("email", "ana@exemplo.com", "senha", "errada"))
                .post("/api/auth/login").then().statusCode(401);
        String jwt = given().contentType("application/json").body(Map.of("email", "ana@exemplo.com", "senha", "segredo123"))
                .post("/api/auth/login").then().statusCode(200).extract().cookie(COOKIE);
        como(jwt).get("/api/auth/me").then().statusCode(200).body("nome", equalTo("Ana"));
    }

    @Test
    void loginComCookieVencidoOuInvalidoAindaFunciona() {
        // Um cookie velho no navegador não pode impedir de entrar de novo.
        given().cookie(COOKIE, "jwt-velho").contentType("application/json")
                .post("/api/auth/teste").then().statusCode(200);
    }

    // ---------------------------------------------------------------- tela inicial e transferências

    @Test
    void resumoTemSaldoPorContaESaldoGeral() {
        String jwt = loginGoogle("token-maria");
        JsonPath r = como(jwt).get("/api/resumo").then().statusCode(200).extract().jsonPath();
        List<BigDecimal> saldos = r.getList("contas.saldoAtual", BigDecimal.class);
        assertFalse(saldos.isEmpty());
        BigDecimal soma = saldos.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, soma.compareTo(r.getObject("saldoGeral", BigDecimal.class)), "saldo geral = soma das contas");

        // No mês atual (sem lançamentos futuros) o saldo do fim do mês é o saldo geral de hoje
        assertEquals(0, r.getObject("saldoGeralFimMes", BigDecimal.class).compareTo(r.getObject("saldoGeral", BigDecimal.class)));

        // Histórico de 6 meses para o gráfico; o último é o mês escolhido
        assertEquals(6, r.getList("historico").size());
        assertEquals(0, r.getObject("historico[-1].entradas", BigDecimal.class)
                .compareTo(r.getObject("entradasMes", BigDecimal.class)));
        assertEquals(0, r.getObject("historico[-2].saidas", BigDecimal.class)
                .compareTo(r.getObject("saidasMesAnterior", BigDecimal.class)));

        // Escolhendo outro mês
        String mesPassado = java.time.YearMonth.now().minusMonths(1).toString();
        como(jwt).get("/api/resumo?mes=" + mesPassado).then().statusCode(200)
                .body("mes", equalTo(mesPassado)).body("historico[-1].mes", equalTo(mesPassado));
        como(jwt).get("/api/resumo?mes=dezembro").then().statusCode(400);
    }

    @Test
    void transferenciaMoveSaldoEntreContas() {
        String jwt = loginGoogle("token-joao");
        long origem = criar(jwt, "/api/contas", Map.of("nome", "Origem", "saldoInicial", 500));
        long destino = criar(jwt, "/api/contas", Map.of("nome", "Destino", "saldoInicial", 0));
        BigDecimal geralAntes = como(jwt).get("/api/resumo").then().extract().jsonPath().getObject("saldoGeral", BigDecimal.class);
        String hoje = LocalDate.now().toString();

        long transf = criar(jwt, "/api/transferencias",
                Map.of("contaOrigemId", origem, "contaDestinoId", destino, "valor", 120.50, "data", hoje));
        assertValor("379.50", saldoAtual(jwt, origem));
        assertValor("120.50", saldoAtual(jwt, destino));
        BigDecimal geralDepois = como(jwt).get("/api/resumo").then().extract().jsonPath().getObject("saldoGeral", BigDecimal.class);
        assertEquals(0, geralAntes.compareTo(geralDepois), "transferência não muda o saldo geral");

        // gerou uma saída na origem e uma entrada no destino, marcadas como transferência
        como(jwt).get("/api/transacoes?contaId=" + origem).then()
                .body("size()", equalTo(1)).body("[0].tipo", equalTo("SAIDA"))
                .body("[0].transferenciaId.toLong()", equalTo(transf));
        long entradaId = como(jwt).get("/api/transacoes?contaId=" + destino).then()
                .body("[0].tipo", equalTo("ENTRADA")).extract().jsonPath().getObject("[0].id", BigDecimal.class).longValue();

        // não pode editar um lado só
        como(jwt).body(Map.of("data", hoje, "descricao", "x", "valor", 1, "tipo", "ENTRADA", "contaId", destino))
                .put("/api/transacoes/" + entradaId).then().statusCode(409);

        // validações
        como(jwt).body(Map.of("contaOrigemId", origem, "contaDestinoId", origem, "valor", 10, "data", hoje))
                .post("/api/transferencias").then().statusCode(400);
        como(jwt).body(Map.of("contaOrigemId", origem, "contaDestinoId", destino, "valor", 0, "data", hoje))
                .post("/api/transferencias").then().statusCode(400);

        como(jwt).get("/api/transferencias").then().statusCode(200)
                .body("find { it.id == " + transf + " }.origem.nome", equalTo("Origem"));

        // excluir um lado exclui a transferência inteira
        como(jwt).delete("/api/transacoes/" + entradaId).then().statusCode(204);
        assertValor("500.00", saldoAtual(jwt, origem));
        assertValor("0.00", saldoAtual(jwt, destino));
        como(jwt).delete("/api/transferencias/" + transf).then().statusCode(404);
    }

    @Test
    void transferenciaEntreContasDeOutroUsuarioRetorna404() {
        String maria = loginGoogle("token-maria");
        String joao = loginGoogle("token-joao");
        long contaMaria = como(maria).get("/api/contas").then().extract().jsonPath().getObject("[0].id", BigDecimal.class).longValue();
        long contaJoao = como(joao).get("/api/contas").then().extract().jsonPath().getObject("[0].id", BigDecimal.class).longValue();
        como(joao).body(Map.of("contaOrigemId", contaMaria, "contaDestinoId", contaJoao, "valor", 10,
                "data", LocalDate.now().toString())).post("/api/transferencias").then().statusCode(404);
    }

    // ---------------------------------------------------------------- extrato

    @Test
    void extratoFechaComOSaldoDaConta() {
        String token = loginGoogle("token-maria");
        JsonPath contas = como(token).get("/api/contas").then().extract().jsonPath();
        long contaId = contas.getObject("find { it.nome == 'Conta Corrente' }.id", BigDecimal.class).longValue();

        LocalDate hoje = LocalDate.now();
        LocalDate inicio = hoje.minusMonths(1).withDayOfMonth(1);
        JsonPath ex = como(token)
                .get("/api/extrato?contaId=" + contaId + "&inicio=" + inicio + "&fim=" + hoje)
                .then().statusCode(200).extract().jsonPath();

        BigDecimal anterior = ex.getObject("saldoAnterior", BigDecimal.class);
        BigDecimal entradas = ex.getObject("totalEntradas", BigDecimal.class);
        BigDecimal saidas = ex.getObject("totalSaidas", BigDecimal.class);
        BigDecimal fim = ex.getObject("saldoFinal", BigDecimal.class);
        List<Object> lancamentos = ex.getList("lancamentos");

        assertFalse(lancamentos.isEmpty(), "deveria ter lançamentos de exemplo");
        assertEquals(0, anterior.add(entradas).subtract(saidas).compareTo(fim), "anterior + entradas - saídas = final");
        assertEquals(0, fim.compareTo(ex.getObject("lancamentos[-1].saldo", BigDecimal.class)),
                "o saldo da última linha é o saldo final");
        // fim = hoje, e não há lançamentos futuros: o saldo final é o saldo atual da conta
        assertEquals(0, fim.compareTo(saldoAtual(token, contaId)));
    }

    @Test
    void extratoExigeConta() {
        String token = loginGoogle("token-maria");
        como(token).get("/api/extrato").then().statusCode(400);
        como(token).get("/api/extrato?contaId=999999").then().statusCode(404);
    }

    // ---------------------------------------------------------------- CRUDs

    @Test
    void crudDeCategoria() {
        String token = loginGoogle("token-maria");

        long id = criar(token, "/api/categorias", Map.of("nome", "Pets", "cor", "#123456"));
        como(token).body(Map.of("nome", "pets")).post("/api/categorias").then().statusCode(409);

        como(token).body(Map.of("nome", "Pet shop", "cor", "#654321")).put("/api/categorias/" + id)
                .then().statusCode(200).body("nome", equalTo("Pet shop")).body("cor", equalTo("#654321"));
        como(token).body(Map.of("nome", "")).put("/api/categorias/" + id).then().statusCode(400);
        como(token).body(Map.of("nome", "X", "cor", "azul")).put("/api/categorias/" + id).then().statusCode(400);

        como(token).delete("/api/categorias/" + id).then().statusCode(204);
        como(token).get("/api/categorias/" + id).then().statusCode(404);
    }

    @Test
    void contaETransacoesAtualizamOSaldo() {
        String token = loginGoogle("token-maria");

        long conta = criar(token, "/api/contas", Map.of("nome", "Carteira", "saldoInicial", 100));
        long categoria = criar(token, "/api/categorias", Map.of("nome", "Teste saldo"));
        String hoje = LocalDate.now().toString();

        long entrada = criar(token, "/api/transacoes", Map.of("data", hoje, "descricao", "Venda", "valor", 50,
                "tipo", "ENTRADA", "contaId", conta));
        long saida = criar(token, "/api/transacoes", Map.of("data", hoje, "descricao", "Lanche", "valor", 30.25,
                "tipo", "SAIDA", "contaId", conta, "categoriaId", categoria));
        assertValor("119.75", saldoAtual(token, conta));

        como(token).body(Map.of("data", hoje, "descricao", "Lanche grande", "valor", 40,
                        "tipo", "SAIDA", "contaId", conta, "categoriaId", categoria))
                .put("/api/transacoes/" + saida).then().statusCode(200).body("descricao", equalTo("Lanche grande"));
        assertValor("110.00", saldoAtual(token, conta));

        como(token).get("/api/transacoes?contaId=" + conta).then().statusCode(200).body("size()", equalTo(2));
        como(token).get("/api/transacoes?contaId=" + conta + "&tipo=SAIDA").then().body("size()", equalTo(1));
        como(token).get("/api/transacoes?categoriaId=" + categoria).then().body("size()", equalTo(1));

        // Não deixa excluir conta/categoria em uso
        como(token).delete("/api/contas/" + conta).then().statusCode(409);
        como(token).delete("/api/categorias/" + categoria).then().statusCode(409);

        como(token).delete("/api/transacoes/" + entrada).then().statusCode(204);
        como(token).delete("/api/transacoes/" + saida).then().statusCode(204);
        assertValor("100.00", saldoAtual(token, conta));

        como(token).body(Map.of("nome", "Carteira de casa", "saldoInicial", 80)).put("/api/contas/" + conta)
                .then().statusCode(200).body("nome", equalTo("Carteira de casa"));
        assertValor("80.00", saldoAtual(token, conta));

        como(token).delete("/api/contas/" + conta).then().statusCode(204);
        como(token).delete("/api/categorias/" + categoria).then().statusCode(204);
    }

    @Test
    void transacaoInvalidaRetorna400() {
        String token = loginGoogle("token-maria");
        long conta = como(token).get("/api/contas").then().extract().jsonPath()
                .getObject("[0].id", BigDecimal.class).longValue();
        String hoje = LocalDate.now().toString();

        como(token).body(Map.of("data", hoje, "descricao", "Negativo", "valor", -5, "tipo", "SAIDA", "contaId", conta))
                .post("/api/transacoes").then().statusCode(400);
        como(token).body(Map.of("data", hoje, "valor", 5, "tipo", "SAIDA", "contaId", conta))
                .post("/api/transacoes").then().statusCode(400);
        como(token).body(Map.of("data", hoje, "descricao", "Sem conta", "valor", 5, "tipo", "SAIDA"))
                .post("/api/transacoes").then().statusCode(400);
        como(token).body(Map.of("data", hoje, "descricao", "Conta de outro", "valor", 5, "tipo", "SAIDA", "contaId", 999999))
                .post("/api/transacoes").then().statusCode(404);
    }

    @Test
    void umUsuarioNaoVeDadosDoOutro() {
        String maria = loginGoogle("token-maria");
        String joao = loginGoogle("token-joao");

        JsonPath contasMaria = como(maria).get("/api/contas").then().extract().jsonPath();
        long contaMaria = contasMaria.getObject("[0].id", BigDecimal.class).longValue();
        long categoriaMaria = como(maria).get("/api/categorias").then().extract().jsonPath()
                .getObject("[0].id", BigDecimal.class).longValue();
        long transacaoMaria = como(maria).get("/api/transacoes?contaId=" + contaMaria).then().extract().jsonPath()
                .getObject("[0].id", BigDecimal.class).longValue();

        como(joao).get("/api/contas/" + contaMaria).then().statusCode(404);
        como(joao).get("/api/extrato?contaId=" + contaMaria).then().statusCode(404);
        como(joao).get("/api/transacoes/" + transacaoMaria).then().statusCode(404);
        como(joao).delete("/api/transacoes/" + transacaoMaria).then().statusCode(404);
        como(joao).body(Map.of("nome", "Hackeada")).put("/api/categorias/" + categoriaMaria).then().statusCode(404);

        List<BigDecimal> idsJoao = como(joao).get("/api/transacoes").then().extract().jsonPath().getList("id", BigDecimal.class);
        assertTrue(idsJoao.stream().noneMatch(id -> id.longValue() == transacaoMaria));

        // a transação da Maria continua lá
        como(maria).get("/api/transacoes/" + transacaoMaria).then().statusCode(200);
    }
}

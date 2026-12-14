# Meu Extrato: gestão financeira (Quarkus + Angular)

Software de gestão financeira pessoal com:

- **Tela inicial** com o **saldo de cada conta** e o **saldo geral** (soma das contas), além de entradas e saídas do mês;
- **Contas** (criar, editar, excluir; com saldo inicial e saldo atual);
- **Categorias** (criar, editar, excluir; com cor);
- **Transações** (entradas e saídas), com **filtros por conta e por categoria** (e também por tipo e período);
- **Transferência entre contas**: tira de uma conta e coloca na outra (gera uma saída e uma entrada ligadas);
- **Extrato** da conta no período (saldo anterior, saldo linha a linha, saldo final);
- **Autenticação com JWT em cookie httpOnly**: cadastro/login com e-mail e senha (BCrypt), login com Google (opcional) e usuário de teste.

| Camada   | Tecnologia |
|----------|------------|
| Backend  | Java 21, **Quarkus** 4 (REST, Hibernate ORM Panache, Hibernate Validator, SmallRye JWT) |
| Frontend | **Angular** 22 (componentes standalone, signals, rotas com guard, interceptor HTTP) |
| Banco    | H2 em arquivo (pasta `dados/`), sem instalar nada. PostgreSQL é opcional (seção 7). |

**Usuário de teste** (já vem com contas, categorias e transações de exemplo):
botão **"Entrar como usuário de teste"**, ou e-mail **`teste@extrato.local`** e senha **`teste123`**.

---

## 1. Como compilar e executar

**Requisitos:** Java 21+ ([adoptium.net](https://adoptium.net)) e Node.js 20+ ([nodejs.org](https://nodejs.org)).
O Maven não precisa ser instalado, porque o projeto traz o `mvnw`.

### Jeito fácil (Windows)
Dê dois cliques em **`iniciar.bat`**. Na primeira vez ele compila o Angular e o Quarkus (leva alguns minutos e precisa de internet) e depois abre `http://localhost:8080`.

### Pelo terminal (passo a passo)
```
cd frontend
npm install
npm run build          # gera o site Angular em src/main/resources/META-INF/resources
cd ..
mvnw.cmd package       # compila o Quarkus e roda os testes (use -DskipTests para pular)
java -jar target\quarkus-app\quarkus-run.jar
```
Abra **http://localhost:8080**. Crie uma conta na aba **"Criar conta"** ou clique em **"Entrar como usuário de teste"**.
No primeiro login cada usuário ganha contas, categorias e transações **fictícias** de exemplo (dá para desligar com `app.dados-exemplo=false`).

> Linux/macOS: use `./mvnw` no lugar de `mvnw.cmd`.

### Modo desenvolvimento (recarrega sozinho ao salvar)
`desenvolver.bat` abre duas janelas:
- `mvnw.cmd quarkus:dev`: API em http://localhost:8080
- `cd frontend && npm start`: Angular em **http://localhost:4200** (use este no navegador)

O `ng serve` repassa as chamadas `/api` para o Quarkus (`frontend/proxy.conf.json`). Assim, para o navegador, site e API ficam no mesmo endereço e o cookie do JWT funciona.

### Testes automatizados
```
mvnw.cmd test
```
São 19 testes de ponta a ponta da API: login, cookie httpOnly, logout que invalida o JWT, CRUDs, filtros, transferência, saldo geral e isolamento entre usuários.

---

## 2. Como funciona a autenticação (JWT + cookie httpOnly)

1. O usuário faz login (`POST /api/auth/login`, `/cadastro`, `/google` ou `/teste`).
2. O backend (`SessaoService`) gera um **JWT assinado com RSA** (chave privada `privateKey.pem`), com `sub` = id do usuário, `upn` = e-mail, `jti` = id único e validade de 8 h.
3. O JWT é devolvido **somente** no cabeçalho `Set-Cookie: extrato_jwt=...; HttpOnly; SameSite=Strict; Path=/`.
   - **HttpOnly**: o JavaScript (inclusive o Angular) não consegue ler o token, o que protege contra roubo por XSS.
   - **SameSite=Strict**: o navegador não envia o cookie em requisições vindas de outros sites, o que protege contra CSRF.
   - O token **não** fica no `localStorage`.
4. Em toda chamada à API o navegador envia o cookie sozinho. O `FiltroAutenticacao` lê o cookie, valida a **assinatura** (chave pública `publicKey.pem`), o **emissor** e a **expiração**, e preenche o `UsuarioLogado`. Sem JWT válido a resposta é **401**.
5. **Logout de verdade:** cada JWT emitido é registrado pelo `jti` na tabela `sessao`. No logout o registro é apagado e o cookie é removido. Assim, mesmo quem copiou o token não consegue mais usá-lo.
6. No Angular, o `exigeLogin` (guard) protege as rotas e o `interceptor401` volta para o login quando a API responde 401.

> As chaves em `src/main/resources/*.pem` são de desenvolvimento. Em produção, gere outras
> (`openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out privateKey.pem` e
> `openssl pkey -in privateKey.pem -pubout -out publicKey.pem`), não as publique e use `app.jwt.cookie-seguro=true` com HTTPS.

## 3. Configurar o login com Google (uns 5 minutos)

O Google só deixa um site usar o login dele se o site tiver um **Client ID**. Ele é gratuito e se cria assim:

1. Acesse **https://console.cloud.google.com** com a sua conta Google.
2. No topo, clique no seletor de projetos e em **Novo projeto**. Dê um nome (ex.: `meu-extrato`) e clique em **Criar**. Depois selecione esse projeto.
3. No menu, vá em **APIs e serviços → Tela de consentimento OAuth** (ou **Google Auth Platform**). Clique em **Começar** e preencha:
   - Nome do app: `Meu Extrato`
   - E-mail de suporte: o seu Gmail
   - Público: **Externo**
   - E-mail de contato: o seu Gmail
   - Aceite os termos e clique em **Criar**.
4. Em **Público (Audience)** → **Usuários de teste**, clique em **Add users** e adicione os Gmails que vão poder entrar no site, incluindo o seu. Enquanto o app estiver "em teste", só esses e-mails conseguem logar.
5. Em **Clientes (Clients)**, clique em **Criar cliente**:
   - Tipo de aplicativo: **Aplicativo da Web**
   - **Origens JavaScript autorizadas**: adicione `http://localhost:8080` **e** `http://localhost`
   - Clique em **Criar**.
6. Copie o **ID do cliente**. Ele termina com `.apps.googleusercontent.com`.
7. Abra `src/main/resources/application.properties` e cole o ID na linha:
   ```
   app.google.client-id=COLE_AQUI.apps.googleusercontent.com
   ```
8. Recompile e rode de novo. No `iniciar.bat`, apague antes a pasta `target` para ele recompilar.

O botão **"Fazer login com o Google"** passa a aparecer na tela inicial.

> **Sem recompilar:** dá para criar o arquivo `config\application.properties` dentro da pasta do projeto, só com a linha `app.google.client-id=...`. O Quarkus lê esse arquivo ao iniciar.

Para esconder o botão de teste e deixar só o Google, coloque `app.login-teste=false` no `application.properties`.

## 4. Como o projeto está organizado

```
extrato-app/
├── pom.xml                       dependências do Quarkus
├── iniciar.bat / desenvolver.bat
├── src/main/java/br/com/setrem/extrato/
│   ├── modelo/        Entidades JPA: Usuario, Sessao, Conta, Categoria, Transacao, Transferencia
│   ├── recurso/       Endpoints REST (a API)
│   │   ├── AuthResource           /api/auth            cadastro, login, Google, teste, me, logout
│   │   ├── ResumoResource         /api/resumo          tela inicial: saldo por conta e saldo geral
│   │   ├── ContaResource          /api/contas          CRUD (com saldo atual)
│   │   ├── CategoriaResource      /api/categorias      CRUD
│   │   ├── TransacaoResource      /api/transacoes      CRUD + filtros ?contaId=&categoriaId=&tipo=&inicio=&fim=
│   │   ├── TransferenciaResource  /api/transferencias  listar, transferir, excluir
│   │   ├── ExtratoResource        /api/extrato         extrato com saldo linha a linha
│   │   └── SiteResource           entrega o index.html do Angular nas rotas do site
│   ├── seguranca/     JWT (SessaoService), FiltroAutenticacao, LoginService (BCrypt), Google
│   └── servico/       SaldoService, TransferenciaService, DadosExemplo
├── src/main/resources/
│   ├── application.properties
│   ├── privateKey.pem / publicKey.pem   chaves do JWT
│   └── META-INF/resources/              (gerado) build do Angular
├── src/test/java/...                    testes da API
└── frontend/                            projeto Angular
    ├── proxy.conf.json                  /api -> localhost:8080 no ng serve
    └── src/app/
        ├── app.ts / app.routes.ts / app.config.ts   layout, rotas, providers (pt-BR, HTTP)
        ├── modelos.ts                    interfaces TypeScript iguais ao JSON da API
        ├── servicos/api.service.ts       chamadas HTTP
        ├── servicos/auth.service.ts      login/logout
        ├── servicos/seguranca.ts         guard das rotas e interceptor 401
        └── telas/                        login, inicio, transacoes, transferencias, extrato, contas, categorias
```

### Regras de negócio importantes
- **Saldo da conta** = saldo inicial + entradas − saídas (`SaldoService`). **Saldo geral** = soma dos saldos das contas.
- **Transferência** (`TransferenciaService`): cria uma `Transferencia` e duas `Transacao` ligadas a ela, uma SAÍDA na origem e uma ENTRADA no destino. O saldo geral não muda. Origem e destino precisam ser diferentes e do mesmo usuário. Excluir a transferência (ou um dos lados) exclui as duas transações. Um lado sozinho não pode ser editado.
- Entradas e saídas do mês na tela inicial **não contam transferências**, porque é dinheiro mudando de conta, não receita nem despesa.
- Cada usuário só vê e altera os próprios dados (todas as consultas filtram por `usuario.id`).

### Testando a API sem o site (Postman, Insomnia, curl)
```
curl -c cookies.txt -X POST http://localhost:8080/api/auth/teste
curl -b cookies.txt http://localhost:8080/api/resumo
curl -b cookies.txt "http://localhost:8080/api/transacoes?contaId=1&categoriaId=2"
curl -b cookies.txt -H "Content-Type: application/json" -X POST http://localhost:8080/api/transferencias \
     -d "{\"contaOrigemId\":1,\"contaDestinoId\":2,\"valor\":100.00,\"data\":\"2026-12-14\"}"
```
(`-c` guarda o cookie do JWT e `-b` o envia, como o navegador faz.)

## 5. Levar para outro computador
**Pronto para rodar (pendrive):** copie a pasta `extrato-app` **já compilada** (com `target`) e coloque dentro dela uma pasta `java` com um JDK 21 portátil (por exemplo, o Temurin de https://adoptium.net, versão .zip). O `iniciar.bat` usa esse Java e não precisa de Node.js, Maven nem internet.

**Só o código:** copie a pasta `extrato-app` **sem** `target`, `dados`, `java`, `frontend/node_modules` e `src/main/resources/META-INF/resources`. Instale Java 21 e Node.js e rode `iniciar.bat` (a primeira vez compila tudo e precisa de internet).
Os dados ficam em `dados/extrato.mv.db`. Apague essa pasta para zerar tudo.

## 6. Configurações (`application.properties`)
| Propriedade | Padrão | Para quê |
|---|---|---|
| `app.jwt.horas` | 8 | validade do login |
| `app.jwt.cookie-seguro` | false | `true` exige HTTPS para o cookie |
| `app.login-teste` | true | mostra o botão "usuário de teste" |
| `app.login-teste.senha` | teste123 | senha do usuário de teste (`teste@extrato.local`) |
| `app.dados-exemplo` | true | cria dados fictícios no primeiro login |
| `app.google.client-id` | vazio | ativa o botão do Google (seção 3) |

## 7. Usar PostgreSQL em vez de H2 (opcional)

Adicione no `pom.xml`:

```xml
<dependency>
    <groupId>io.quarkus</groupId>
    <artifactId>quarkus-jdbc-postgresql</artifactId>
</dependency>
```

Troque a parte do banco no `application.properties` pelas linhas comentadas de PostgreSQL. As tabelas são criadas automaticamente.

## 8. Docker (opcional)

Como no documento "Implantar App Quarkus no Docker":

```
cd frontend && npm install && npm run build && cd ..
mvnw.cmd package -DskipTests
docker build -f src/main/docker/Dockerfile.jvm -t meu-extrato .
docker run -i --rm -p 8080:8080 meu-extrato
```

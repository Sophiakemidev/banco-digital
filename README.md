# Banco Digital API

![CI](https://github.com/Sophiakemidev/banco-digital/actions/workflows/ci.yml/badge.svg)

API REST em **Java e Spring Boot** que simula as operações de um banco digital: cadastro de clientes, contas, depósitos, saques, transferências, saldo e extrato.

> **Ambiente de simulação.** Todos os clientes, CPFs e valores são fictícios. Não há integração com nenhum sistema financeiro real.

![Painel do Banco Digital com saldo, ações e extrato](docs/tela-painel.jpg)

## Objetivo

Aplicar programação orientada a objetos, banco de dados relacional, regras de negócio e testes automatizados em um cenário em que **erro não é aceitável**:
- o saldo nunca pode ficar negativo;
- uma transferência não pode ser executada duas vezes;
- um cliente não pode acessar a conta de outro.

## Funcionalidades

- Cadastro de clientes fictícios, com validação de CPF.
- Autenticação com JWT.
- Abertura de contas corrente e poupança.
- Consulta de saldo e de extrato por período (no horário de Brasília), com paginação.
- Depósitos, saques e transferências entre contas.
- Controle de acesso: cada cliente só enxerga e movimenta as próprias contas.
- Validação de valores: positivos, com até 2 casas decimais e até R$ 1.000.000,00 por operação.
- Prevenção de transferências duplicadas com `Idempotency-Key`.
- Proteção contra operações simultâneas, com bloqueio de linha no PostgreSQL.
- Erros padronizados no formato Problem Details (RFC 9457).
- Interface web simples e responsiva, servida pela própria aplicação.
- Documentação interativa com Swagger.
- 39 testes automatizados, para operações aceitas e recusadas.

## Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4 (Web MVC, Data JPA, Security, Validation) |
| Banco de dados | PostgreSQL 17 com migrações Flyway |
| Autenticação | JWT (OAuth2 Resource Server, HS256) e senhas com BCrypt |
| Interface | HTML, CSS e JavaScript, sem framework e sem build |
| Documentação | springdoc-openapi (Swagger UI) |
| Testes | JUnit 5, AssertJ, MockMvc |
| CI | GitHub Actions com PostgreSQL |

## Contribuição individual

Projeto individual.

## Interface web

Ao subir a aplicação, a interface fica em **http://localhost:8080**. Ela usa só a API REST pública do projeto, com o mesmo token JWT, e não tem acesso privilegiado ao banco de dados.

| Login | Celular |
|---|---|
| ![Tela de login com opção de entrar com a conta demo](docs/tela-login.jpg) | ![Painel no celular](docs/tela-celular.jpg) |

Detalhes de implementação:
- **Valores em reais:** aceita `120,00` ou `120.00` e envia o valor ao JSON como texto numérico, sem passar por `float` do JavaScript, para não perder centavos.
- **Idempotência:** cada transferência ganha uma `Idempotency-Key` (UUID) ao abrir a janela. Se o envio falhar e você tentar de novo, a mesma chave é reaproveitada, e a API nunca executa a transferência duas vezes.
- **Mensagens de erro:** são as que a API devolve, com o campo inválido destacado.
- **Sessão:** o token fica só na aba (`sessionStorage`). Se ele expirar, a tela volta para o login.

## Demonstração: transferência sem saldo

Cenário: a conta da Ana tem **R$ 100,00** e ela tenta transferir **R$ 120,00** para o Bruno.

**Pela interface:** entre com "Preencher com a conta demo", clique em **Transferir** e informe a conta `20000002` e o valor `120,00`.

![Transferência de R$ 120,00 recusada por saldo insuficiente](docs/tela-transferencia-recusada.jpg)

**Pelo terminal:**

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo   # terminal 1
./scripts/demo-transferencia-recusada.sh                  # terminal 2
```

Resposta da API (HTTP 422):

```json
{
  "title": "Unprocessable Content",
  "status": 422,
  "detail": "Saldo insuficiente para realizar a operação.",
  "codigo": "SALDO_INSUFICIENTE"
}
```

O teste [`TransferenciaIT`](src/test/java/com/sophiaakemi/banco/integracao/TransferenciaIT.java) comprova que nada mudou: ele confere que os dois saldos continuam R$ 100,00 e R$ 50,00 e que nenhuma transferência ou linha de extrato foi gravada.

```bash
./mvnw test -Dtest=TransferenciaIT#transferenciaSemSaldoNaoAlteraNada
```

## Arquitetura

O código é organizado por funcionalidade, e cada uma segue as camadas abaixo:

```
Controller  →  Service  →  Entidade (regras)  →  Repository  →  PostgreSQL
 (HTTP e        (transação,   (Conta.sacar,       (Spring Data
  validação)     permissões)   Conta.depositar)     JPA)
```

```
src/main/java/com/sophiaakemi/banco/
├── auth/            cadastro, login e geração do token JWT
├── cliente/         entidade Cliente e validação de CPF
├── conta/           entidade Conta (regras de saldo), saldo, extrato, depósito e saque
├── transacao/       linhas do extrato (imutáveis)
├── transferencia/   transferências com idempotência e bloqueio das contas
├── comum/           erros de negócio, regras de dinheiro e tratador global de erros
├── config/          segurança (JWT) e Swagger
└── demo/            clientes fictícios para demonstração (perfil "demo")

src/main/resources/static/   interface web (index.html, app/app.css, app/app.js)
```

### Como uma transferência é processada

1. **Idempotência:** se a `Idempotency-Key` já foi usada pelo cliente, a API devolve a transferência original com HTTP 200, sem executar de novo. Isso vale também para duas requisições iguais que chegam **ao mesmo tempo**: a restrição `UNIQUE` do banco barra a segunda, e a API responde a ela com a transferência que foi gravada. Se a chave voltar com outros dados, a resposta é HTTP 409.
2. **Bloqueio:** as duas contas são lidas com `SELECT ... FOR UPDATE`, sempre na mesma ordem para evitar *deadlock*. Pedidos simultâneos esperam a vez.
3. **Regras:** `Conta.enviarTransferencia()` confere o saldo **antes** de alterar qualquer valor. Se faltar saldo, lança `ErroDeNegocio` e a transação inteira é desfeita.
4. **Gravação:** a transferência e as duas linhas de extrato são salvas na mesma transação. Ou tudo é gravado, ou nada é.

### Modelagem do banco de dados

```mermaid
erDiagram
    CLIENTES ||--o{ CONTAS : possui
    CONTAS ||--o{ TRANSACOES : registra
    CONTAS ||--o{ TRANSFERENCIAS : "origem / destino"
    TRANSFERENCIAS ||--|{ TRANSACOES : gera

    CLIENTES { bigint id PK
        varchar nome
        varchar cpf UK
        varchar email UK
        varchar senha_hash }
    CONTAS { bigint id PK
        varchar numero UK
        varchar tipo
        numeric saldo "CHECK saldo >= 0"
        bigint cliente_id FK
        bigint versao }
    TRANSFERENCIAS { uuid id PK
        bigint conta_origem_id FK
        bigint conta_destino_id FK
        numeric valor
        varchar chave_idempotencia "UNIQUE por cliente" }
    TRANSACOES { bigint id PK
        bigint conta_id FK
        varchar tipo
        numeric valor
        numeric saldo_apos
        uuid transferencia_id FK }
```

O banco de dados é a segunda linha de defesa:
- `CHECK (saldo >= 0)` barra saldo negativo mesmo se houver um erro no código.
- `UNIQUE (cliente_id, chave_idempotencia)` barra duas transferências duplicadas que cheguem ao mesmo tempo.

O esquema completo está em [`V1__esquema_inicial.sql`](src/main/resources/db/migration/V1__esquema_inicial.sql).

## Como executar

**Pré-requisitos:** Java 21 e PostgreSQL 17. O Maven já vem no projeto (`./mvnw`).

```bash
# 1. Criar o usuário e os bancos (uma vez só)
psql -d postgres -c "CREATE ROLE banco LOGIN PASSWORD 'banco';"
psql -d postgres -c "CREATE DATABASE banco OWNER banco;"
psql -d postgres -c "CREATE DATABASE banco_test OWNER banco;"

# 2. Subir a API com os dados fictícios de demonstração
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

- Interface: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html

As tabelas são criadas automaticamente pelo Flyway.

### Variáveis de ambiente

| Variável | Padrão | Uso |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/banco` | Endereço do banco |
| `DB_USER` / `DB_PASSWORD` | `banco` / `banco` | Credenciais do banco |
| `JWT_SECRET` | nenhum | Segredo do token, com 32 caracteres ou mais. **Sem ele a API não inicia.** Os perfis `demo` e `test` trazem um segredo próprio só para uso local. |

### Usuários de demonstração (perfil `demo`)

| Cliente | Email | Senha | Conta | Saldo inicial |
|---|---|---|---|---|
| Ana Souza | ana@exemplo.com | senha-demo-123 | 10000001 | R$ 100,00 |
| Bruno Lima | bruno@exemplo.com | senha-demo-123 | 20000002 | R$ 50,00 |

Os CPFs desses clientes têm dígitos verificadores errados **de propósito**, para nunca coincidirem com o CPF de uma pessoa real. Eles são gravados direto no banco, sem passar pela validação do cadastro.

## Endpoints

| Método | Rota | Descrição | Autenticação |
|---|---|---|---|
| POST | `/auth/cadastro` | Cadastra um cliente e devolve o token | Não |
| POST | `/auth/login` | Faz login e devolve o token | Não |
| POST | `/contas` | Abre uma conta (`CORRENTE` ou `POUPANCA`) | Sim |
| GET | `/contas` | Lista as contas do cliente | Sim |
| GET | `/contas/{numero}/saldo` | Consulta o saldo | Sim |
| GET | `/contas/{numero}/extrato?de=&ate=&pagina=&tamanho=` | Extrato por período (datas no horário de Brasília; padrão: últimos 30 dias), do mais recente ao mais antigo | Sim |
| POST | `/contas/{numero}/depositos` | Faz um depósito | Sim |
| POST | `/contas/{numero}/saques` | Faz um saque | Sim |
| POST | `/transferencias` | Transfere entre contas (exige `Idempotency-Key`) | Sim |

Os exemplos prontos para executar estão em [`requests.http`](requests.http).

### Exemplo: transferência aceita

```http
POST /transferencias
Authorization: Bearer <token>
Idempotency-Key: 7b1d6f0e-0001
Content-Type: application/json

{ "contaOrigem": "10000001", "contaDestino": "20000002", "valor": 25.00, "descricao": "Almoço" }
```

```json
HTTP/1.1 201 Created
{
  "id": "3f2c...",
  "contaOrigem": "10000001",
  "contaDestino": "20000002",
  "valor": 25.00,
  "saldoOrigemApos": 75.00,
  "descricao": "Almoço",
  "repeticao": false
}
```

### Códigos de resposta

| HTTP | `codigo` | Quando |
|---|---|---|
| 400 | `DADOS_INVALIDOS` | Campo ausente ou fora do formato. A resposta lista cada campo. |
| 400 | `CHAVE_IDEMPOTENCIA_OBRIGATORIA` | Transferência sem `Idempotency-Key` |
| 401 | `NAO_AUTENTICADO` / `CREDENCIAIS_INVALIDAS` | Token ausente ou inválido, ou login errado |
| 404 | `CONTA_NAO_ENCONTRADA` | A conta não existe **ou é de outro cliente**. A API não revela qual dos dois. |
| 404 | `CONTA_DESTINO_NAO_ENCONTRADA` | A conta de destino não existe |
| 409 | `CADASTRO_DUPLICADO` / `CHAVE_IDEMPOTENCIA_REUTILIZADA` | Email ou CPF repetido, ou chave usada com outros dados |
| 422 | `SALDO_INSUFICIENTE` / `MESMA_CONTA` / `VALOR_INVALIDO` | A operação viola uma regra de negócio |

## Testes

```bash
./mvnw test
```

São 39 testes, que rodam contra um **PostgreSQL real** (banco `banco_test`) e limpam as tabelas antes de cada caso.

| Tipo | Arquivo | O que garante |
|---|---|---|
| Unidade | `ContaTest`, `CpfValidatorTest`, `SegurancaConfigTest` | Regras de saldo e de valores, sem Spring nem banco; CPF válido e inválido; a API não inicia sem segredo JWT forte |
| Integração | `AutenticacaoIT` | Cadastro, validações, email duplicado, login errado, token obrigatório |
| Integração | `OperacoesIT` | Depósito, saque, saque sem saldo, extrato por período (incluindo a virada de dia no fuso de Brasília), paginação e isolamento entre clientes |
| Integração | `TransferenciaIT` | Transferência aceita, recusada por saldo, duplicada, chave reutilizada, mesma conta, destino inexistente |
| Integração | `InterfaceWebIT` | As telas abrem sem login, mas os dados continuam exigindo token |
| Concorrência | `ConcorrenciaIT` | 10 transferências simultâneas de R$ 20 com R$ 100 de saldo: **exatamente 5 passam**, e o saldo final é R$ 0,00. A mesma transferência enviada duas vezes ao mesmo tempo é executada uma vez só, e as duas requisições recebem o mesmo resultado. |

O GitHub Actions roda todos os testes a cada envio, com um PostgreSQL próprio.

## Limitações conhecidas

- Não há refresh token: o token expira em 60 minutos e o cliente precisa fazer login de novo.
- Não há limite de tentativas de login (*rate limit*).
- O número da conta é gerado aleatoriamente, sem dígito verificador.
- Não existem perfis de administrador nem bloqueio de contas.
- Os valores estão sempre em reais, sem outras moedas.

## Melhorias futuras

- [ ] Refresh token e revogação de sessões
- [ ] Rate limit no login
- [ ] Limite diário de transferências por cliente
- [ ] Agendamento de transferências
- [ ] Docker Compose para subir API e banco com um comando
- [ ] Exportação das transações para o **Case 02: Dashboard de inteligência financeira**

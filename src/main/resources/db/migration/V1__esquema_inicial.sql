-- Clientes fictícios do banco
CREATE TABLE clientes (
    id          BIGSERIAL    PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    cpf         VARCHAR(11)  NOT NULL UNIQUE CHECK (cpf ~ '^[0-9]{11}$'),
    email       VARCHAR(200) NOT NULL UNIQUE,
    senha_hash  VARCHAR(100) NOT NULL,
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE contas (
    id          BIGSERIAL     PRIMARY KEY,
    numero      VARCHAR(8)    NOT NULL UNIQUE,
    agencia     VARCHAR(4)    NOT NULL DEFAULT '0001',
    tipo        VARCHAR(20)   NOT NULL CHECK (tipo IN ('CORRENTE', 'POUPANCA')),
    -- Segunda linha de defesa: mesmo com um bug no código, o banco não aceita saldo negativo.
    saldo       NUMERIC(19,2) NOT NULL DEFAULT 0 CHECK (saldo >= 0),
    cliente_id  BIGINT        NOT NULL REFERENCES clientes(id),
    versao      BIGINT        NOT NULL DEFAULT 0,
    criada_em   TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_contas_cliente ON contas (cliente_id);

CREATE TABLE transferencias (
    id                  UUID          PRIMARY KEY,
    cliente_id          BIGINT        NOT NULL REFERENCES clientes(id),
    conta_origem_id     BIGINT        NOT NULL REFERENCES contas(id),
    conta_destino_id    BIGINT        NOT NULL REFERENCES contas(id),
    valor               NUMERIC(19,2) NOT NULL CHECK (valor > 0),
    descricao           VARCHAR(140),
    chave_idempotencia  VARCHAR(80)   NOT NULL,
    criada_em           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CHECK (conta_origem_id <> conta_destino_id),
    -- Impede que a mesma requisição de transferência seja executada duas vezes.
    UNIQUE (cliente_id, chave_idempotencia)
);

-- Cada linha do extrato
CREATE TABLE transacoes (
    id                BIGSERIAL     PRIMARY KEY,
    conta_id          BIGINT        NOT NULL REFERENCES contas(id),
    tipo              VARCHAR(30)   NOT NULL CHECK (tipo IN ('DEPOSITO', 'SAQUE', 'TRANSFERENCIA_ENVIADA', 'TRANSFERENCIA_RECEBIDA')),
    valor             NUMERIC(19,2) NOT NULL CHECK (valor > 0),
    saldo_apos        NUMERIC(19,2) NOT NULL,
    descricao         VARCHAR(140),
    transferencia_id  UUID          REFERENCES transferencias(id),
    criada_em         TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_transacoes_conta_data ON transacoes (conta_id, criada_em DESC);

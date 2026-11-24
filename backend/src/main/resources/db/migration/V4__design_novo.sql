-- Design novo (etapa 2): cor da lista, modo de aprovação, regras do aluguel, logo,
-- situação do cliente e dados extras do carro (PostgreSQL e H2 em modo PostgreSQL).
-- Toda coluna nova tem DEFAULT ou aceita nulo: o seed de desenvolvimento (V900) continua inserindo sem citá-las.

-- Locadora
ALTER TABLE locadoras ADD COLUMN modo_aprovacao varchar(15) NOT NULL DEFAULT 'POR_PEDIDO';
ALTER TABLE locadoras ADD COLUMN regras_aluguel varchar(5000);
ALTER TABLE locadoras ADD COLUMN logo_tipo varchar(50);
ALTER TABLE locadoras ADD COLUMN logo_atualizado_em timestamp;
ALTER TABLE locadoras ADD CONSTRAINT ck_locadoras_modo_aprovacao
    CHECK (modo_aprovacao IN ('POR_PEDIDO', 'POR_CLIENTE', 'MISTO'));

-- Os bytes do logo ficam em tabela própria, para listar locadoras sem carregá-los
CREATE TABLE locadora_logo (
    locadora_id  bigint PRIMARY KEY REFERENCES locadoras (id),
    bytes        bytea  NOT NULL
);

-- Quem tem uma cor fora das 6 da lista volta para o azul padrão
UPDATE locadoras SET cor_principal = '#1A5FD0'
 WHERE upper(cor_principal) NOT IN ('#1A5FD0', '#C8102E', '#0F5E66', '#1B7A3E', '#6B3FC4', '#3A4350');

-- Cliente: situação na locadora
ALTER TABLE clientes ADD COLUMN situacao varchar(10) NOT NULL DEFAULT 'AGUARDANDO';
ALTER TABLE clientes ADD CONSTRAINT ck_clientes_situacao
    CHECK (situacao IN ('AGUARDANDO', 'APROVADO', 'BLOQUEADO'));

-- Quem já devolveu um carro com sucesso já é cliente aprovado
UPDATE clientes SET situacao = 'APROVADO'
 WHERE id IN (SELECT cliente_id FROM pedidos_aluguel WHERE status = 'DEVOLVIDO');

-- Automóvel
ALTER TABLE automoveis ADD COLUMN caucao numeric(10,2);
ALTER TABLE automoveis ADD COLUMN ar_condicionado boolean NOT NULL DEFAULT false;
ALTER TABLE automoveis ADD COLUMN aprovacao_propria boolean NOT NULL DEFAULT false;

CREATE TABLE automovel_itens_incluidos (
    automovel_id  bigint      NOT NULL REFERENCES automoveis (id),
    ordem         integer     NOT NULL,
    item          varchar(60) NOT NULL,
    PRIMARY KEY (automovel_id, ordem)
);

-- Equipe da locadora: o dono pode desativar e reativar atendentes. Desativado não entra.
-- Todos os que já existem continuam ativos (DEFAULT true).
ALTER TABLE funcionarios ADD COLUMN ativo boolean NOT NULL DEFAULT true;

-- O índice único em lower(email) (e-mail da equipe único em qualquer caixa) fica na migração Java
-- V8_1 (db/migration/V8_1__IndiceDoEmailDaEquipe), porque o H2 dos testes não aceita índice por expressão.

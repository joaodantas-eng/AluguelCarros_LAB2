-- Trava otimista: duas pessoas salvando as configurações da locadora ao mesmo tempo não se sobrescrevem em silêncio
ALTER TABLE locadoras ADD COLUMN versao BIGINT NOT NULL DEFAULT 0;

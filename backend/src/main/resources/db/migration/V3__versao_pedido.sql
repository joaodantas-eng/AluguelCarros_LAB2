-- Trava otimista: duas pessoas mudando o mesmo pedido ao mesmo tempo não se sobrescrevem em silêncio
ALTER TABLE pedidos_aluguel ADD COLUMN versao BIGINT NOT NULL DEFAULT 0;

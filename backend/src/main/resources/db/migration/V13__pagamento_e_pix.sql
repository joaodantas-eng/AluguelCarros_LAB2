-- Pagamento do pedido (só registro, o site não processa pagamento) e chave Pix da locadora.
-- Pedidos que já existem ficam "a combinar".
ALTER TABLE pedidos_aluguel ADD COLUMN situacao_pagamento varchar(20) NOT NULL DEFAULT 'A_COMBINAR';
ALTER TABLE pedidos_aluguel ADD COLUMN pago_em timestamp;
ALTER TABLE locadoras ADD COLUMN chave_pix varchar(120);

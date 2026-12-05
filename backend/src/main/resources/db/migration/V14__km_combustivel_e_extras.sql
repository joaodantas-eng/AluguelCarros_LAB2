-- Km e combustível na retirada e na devolução, e os extras calculados na devolução com as regras gravadas
-- no pedido. Tudo opcional: nulo = não informado ou não calculado. Pedidos que já existem ficam sem extras.
ALTER TABLE pedidos_aluguel ADD COLUMN km_retirada integer;
ALTER TABLE pedidos_aluguel ADD COLUMN km_devolucao integer;
ALTER TABLE pedidos_aluguel ADD COLUMN combustivel_retirada varchar(20);
ALTER TABLE pedidos_aluguel ADD COLUMN combustivel_devolucao varchar(20);
ALTER TABLE pedidos_aluguel ADD COLUMN km_excedente integer;
ALTER TABLE pedidos_aluguel ADD COLUMN valor_km_extra numeric(10,2);
ALTER TABLE pedidos_aluguel ADD COLUMN horas_atraso integer;
ALTER TABLE pedidos_aluguel ADD COLUMN valor_atraso numeric(10,2);
ALTER TABLE pedidos_aluguel ADD COLUMN valor_extras numeric(10,2) NOT NULL DEFAULT 0;

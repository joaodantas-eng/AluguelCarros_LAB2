-- Desconto por período longo: percentual a partir de 7 diárias e a partir de 30 diárias (0 a 50%).
-- Nulo quer dizer "sem desconto"; as locadoras que já existem ficam sem desconto.
ALTER TABLE locadoras ADD COLUMN desconto_semana_pct integer;
ALTER TABLE locadoras ADD COLUMN desconto_mes_pct integer;

-- O desconto fica gravado no pedido quando ele é criado: os pedidos que já existem ficam com 0
-- e o valor_total deles não muda.
ALTER TABLE pedidos_aluguel ADD COLUMN desconto_pct integer NOT NULL DEFAULT 0;
ALTER TABLE pedidos_aluguel ADD COLUMN valor_desconto numeric(10,2) NOT NULL DEFAULT 0;

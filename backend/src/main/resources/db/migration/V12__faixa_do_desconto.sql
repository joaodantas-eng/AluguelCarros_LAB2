-- Faixa do desconto por período que deu o desconto do pedido (7 ou 30 diárias), para a frase citar a certa.
-- Nulo quando não houve desconto (inclusive nos pedidos que já existem, que estão com desconto_pct = 0).
ALTER TABLE pedidos_aluguel ADD COLUMN faixa_desconto_dias integer;

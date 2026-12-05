-- O pagamento dos extras da devolução (km excedente e atraso) fica separado do pagamento do aluguel.
-- Pedidos que já existem ficam com os extras "a combinar" (só importa quando há extras).
ALTER TABLE pedidos_aluguel ADD COLUMN extras_pagos boolean NOT NULL DEFAULT false;

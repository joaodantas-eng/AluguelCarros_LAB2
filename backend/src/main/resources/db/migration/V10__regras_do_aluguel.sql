-- Regras claras do aluguel: combustível, quilometragem, franquia do seguro e taxa por hora de atraso.
-- As locadoras que já existem ficam no padrão (mesmo nível de combustível, km livre, sem franquia nem taxa).
ALTER TABLE locadoras ADD COLUMN regra_combustivel varchar(20) NOT NULL DEFAULT 'MESMO_NIVEL';
ALTER TABLE locadoras ADD COLUMN km_livre boolean NOT NULL DEFAULT true;
ALTER TABLE locadoras ADD COLUMN km_limite_dia integer;
ALTER TABLE locadoras ADD COLUMN valor_km_excedente numeric(10,2);
ALTER TABLE locadoras ADD COLUMN franquia_seguro numeric(10,2);
ALTER TABLE locadoras ADD COLUMN taxa_atraso_hora numeric(10,2);

-- Retrato das regras no pedido, gravado quando ele é criado: o que vale para o pedido é o combinado
-- naquele momento, mesmo que a locadora mude depois. Pedidos antigos ficam com nulo ("sem regra").
-- Sem limite de km gravado quer dizer quilometragem livre.
ALTER TABLE pedidos_aluguel ADD COLUMN regra_combustivel varchar(20);
ALTER TABLE pedidos_aluguel ADD COLUMN km_limite_dia integer;
ALTER TABLE pedidos_aluguel ADD COLUMN valor_km_excedente numeric(10,2);
ALTER TABLE pedidos_aluguel ADD COLUMN franquia_seguro numeric(10,2);
ALTER TABLE pedidos_aluguel ADD COLUMN taxa_atraso_hora numeric(10,2);

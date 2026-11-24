-- Dados da tabela FIPE guardados no carro (opcionais, preenchidos pela consulta automática ou à mão)
ALTER TABLE automoveis ADD COLUMN codigo_fipe varchar(10);
ALTER TABLE automoveis ADD COLUMN combustivel varchar(30);

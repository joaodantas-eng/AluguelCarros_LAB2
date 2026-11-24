-- Dados de exemplo (SOMENTE perfil dev): Locadora Estrela, fictícia.
-- Senha de todos os usuários de exemplo: 123456 (hash BCrypt).

INSERT INTO locadoras (nome, slug, cnpj, cor_principal, endereco, telefone, whatsapp, intervalo_entre_alugueis_dias, ativa)
VALUES ('Locadora Estrela', 'estrela', '11222333000181', '#1A5FD0',
        'Av. Afonso Pena, 1500 — Belo Horizonte/MG', '3130001500', '31990001500', 1, true);

INSERT INTO usuarios (nome, senha, locadora_id) VALUES ('Dona Estrela', '$2a$10$QsTySjg1xQG65cFN.p2E3u8N6lX9VT7k.wfa0fmbK8lQC/ClnQsT6', (SELECT id FROM locadoras WHERE slug = 'estrela'));
INSERT INTO funcionarios (id, email, papel)
VALUES ((SELECT MAX(id) FROM usuarios), 'dono@estrela.test', 'DONO');

INSERT INTO usuarios (nome, senha, locadora_id) VALUES ('Atendente Estrela', '$2a$10$QsTySjg1xQG65cFN.p2E3u8N6lX9VT7k.wfa0fmbK8lQC/ClnQsT6', (SELECT id FROM locadoras WHERE slug = 'estrela'));
INSERT INTO funcionarios (id, email, papel)
VALUES ((SELECT MAX(id) FROM usuarios), 'atendente@estrela.test', 'ATENDENTE');

INSERT INTO usuarios (nome, senha, locadora_id) VALUES ('Maria Souza', '$2a$10$QsTySjg1xQG65cFN.p2E3u8N6lX9VT7k.wfa0fmbK8lQC/ClnQsT6', (SELECT id FROM locadoras WHERE slug = 'estrela'));
INSERT INTO clientes (id, locadora_id, cpf, celular)
VALUES ((SELECT MAX(id) FROM usuarios), (SELECT id FROM locadoras WHERE slug = 'estrela'), '12345678900', '31988887777');

INSERT INTO automoveis (locadora_id, marca, modelo, ano, cor, placa, numero_frota, categoria, cambio, lugares, malas, valor_diaria, ativo, observacao_documentos) VALUES
((SELECT id FROM locadoras WHERE slug = 'estrela'), 'Chevrolet', 'Onix', 2023, 'Branco', 'ABC1D23', 1, 'HATCH', 'MANUAL', 5, 2, 129.00, true, NULL),
((SELECT id FROM locadoras WHERE slug = 'estrela'), 'Hyundai', 'HB20', 2023, 'Prata', 'ABC2E34', 2, 'HATCH', 'AUTOMATICO', 5, 2, 149.00, true, NULL),
((SELECT id FROM locadoras WHERE slug = 'estrela'), 'Fiat', 'Argo', 2022, 'Vermelho', 'ABC3F45', 3, 'HATCH', 'MANUAL', 5, 2, 139.00, true, NULL),
((SELECT id FROM locadoras WHERE slug = 'estrela'), 'Toyota', 'Corolla', 2024, 'Preto', 'ABC4G56', 4, 'SEDA', 'AUTOMATICO', 5, 3, 259.00, true, NULL),
((SELECT id FROM locadoras WHERE slug = 'estrela'), 'Volkswagen', 'Virtus', 2023, 'Cinza', 'ABC5H67', 5, 'SEDA', 'AUTOMATICO', 5, 3, 199.00, true, NULL),
((SELECT id FROM locadoras WHERE slug = 'estrela'), 'Hyundai', 'Creta', 2024, 'Branco', 'ABC6J78', 6, 'SUV', 'AUTOMATICO', 5, 3, 279.00, true, NULL),
((SELECT id FROM locadoras WHERE slug = 'estrela'), 'Jeep', 'Compass', 2024, 'Cinza', 'ABC7K89', 7, 'SUV', 'AUTOMATICO', 5, 4, 389.00, true, 'Caução de R$ 500, combinada na retirada'),
((SELECT id FROM locadoras WHERE slug = 'estrela'), 'Renault', 'Duster', 2022, 'Azul', 'ABC8L90', 8, 'SUV', 'MANUAL', 5, 3, 229.00, true, NULL);

INSERT INTO automovel_documentos (automovel_id, documento)
SELECT id, 'CNH' FROM automoveis WHERE locadora_id = (SELECT id FROM locadoras WHERE slug = 'estrela');
INSERT INTO automovel_documentos (automovel_id, documento)
SELECT id, 'COMPROVANTE_RESIDENCIA' FROM automoveis WHERE locadora_id = (SELECT id FROM locadoras WHERE slug = 'estrela');

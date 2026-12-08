-- Primeiros passos da locadora nova: o dono pode esconder o cartão, e o último passo
-- (revisar contrato e regras) fica feito quando ele salva as configurações.
ALTER TABLE locadoras ADD COLUMN primeiros_passos_ocultos boolean NOT NULL DEFAULT false;
ALTER TABLE locadoras ADD COLUMN configuracoes_revisadas boolean NOT NULL DEFAULT false;

-- As locadoras que já existem estão em uso: o passo de revisão já vale como feito.
UPDATE locadoras SET configuracoes_revisadas = true;

-- Hora da última troca de senha. Nulo = nunca trocou.
-- Token emitido antes dela (iat) é recusado: trocar a senha derruba as sessões antigas.
ALTER TABLE usuarios ADD COLUMN senha_alterada_em timestamp;

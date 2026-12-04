-- Suporte ao relatório patrimonial: valor de aquisição é opcional (nem todo item
-- possui esse dado registrado, ex.: itens antigos ou doados).

ALTER TABLE item ADD COLUMN valor_aquisicao NUMERIC(14,2);

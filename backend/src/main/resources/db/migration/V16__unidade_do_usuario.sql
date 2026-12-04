-- Unidade à qual o usuário pertence. Obrigatória para o cliente externo (USER): os chamados que
-- ele abre ficam sempre vinculados a essa unidade, e ele só pode relacionar itens dela.
ALTER TABLE users ADD COLUMN unidade_id BIGINT REFERENCES unidade_organizacional(id);

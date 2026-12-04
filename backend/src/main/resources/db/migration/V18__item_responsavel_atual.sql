-- Coluna mapeada em Item.responsavelAtual, criada originalmente por uma V9 que nunca foi versionada.
ALTER TABLE item ADD COLUMN IF NOT EXISTS responsavel_atual VARCHAR(255);

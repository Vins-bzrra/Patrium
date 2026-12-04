-- Histórico de movimento ganha observação (ex.: "substitui PAT-123" / "substituído por PAT-456").
ALTER TABLE movement_history ADD COLUMN observacao VARCHAR(255);

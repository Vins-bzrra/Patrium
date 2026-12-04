-- O vínculo se inverte: a transferência passa a poder ser aberta a partir de um chamado
-- (um chamado pode originar várias transferências). Os vínculos existentes são preservados.

ALTER TABLE transferencia ADD COLUMN chamado_id BIGINT REFERENCES chamado(id);

UPDATE transferencia t SET chamado_id = c.id FROM chamado c WHERE c.transferencia_id = t.id;

ALTER TABLE chamado DROP COLUMN transferencia_id;

CREATE INDEX idx_transferencia_chamado ON transferencia (chamado_id);

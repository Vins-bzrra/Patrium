-- Tipos de transferência, destino por item, termos por parte e substituição de bens.
-- Ver docs/PLANO_FLUXOS_TRANSFERENCIA.md.

-- 1. Transferência: tipo (backfill: ENTRE_UNIDADES quando algum item sai de outra unidade, senão INTERNA).
ALTER TABLE transferencia ADD COLUMN tipo VARCHAR(30);
UPDATE transferencia t SET tipo = CASE
    WHEN t.unidade_destino_id IS NOT NULL AND EXISTS (
        SELECT 1 FROM item_transferencia it
        WHERE it.transferencia_id = t.id AND it.unidade_origem_id <> t.unidade_destino_id)
    THEN 'ENTRE_UNIDADES'
    ELSE 'INTERNA'
END;
ALTER TABLE transferencia ALTER COLUMN tipo SET NOT NULL;

-- 2. Itens: papel e destino próprio. Substituição aponta o item entregue para o recolhido que ele substitui.
ALTER TABLE item_transferencia ADD COLUMN papel VARCHAR(20);
UPDATE item_transferencia SET papel = 'MOVIMENTADO';
ALTER TABLE item_transferencia ALTER COLUMN papel SET NOT NULL;
ALTER TABLE item_transferencia ADD COLUMN unidade_destino_id BIGINT REFERENCES unidade_organizacional(id);
ALTER TABLE item_transferencia ADD COLUMN localizacao_destino_id BIGINT REFERENCES localizacao(id);
ALTER TABLE item_transferencia ADD COLUMN substitui_id BIGINT REFERENCES item_transferencia(id);
ALTER TABLE item_transferencia ADD COLUMN status_final_item VARCHAR(30);
UPDATE item_transferencia it SET unidade_destino_id = t.unidade_destino_id,
                                 localizacao_destino_id = t.localizacao_destino_id
FROM transferencia t WHERE t.id = it.transferencia_id;
CREATE INDEX idx_item_transferencia_papel ON item_transferencia (transferencia_id, papel);

-- 3. Termos por parte: uma transferência passa a poder ter um termo por quem recebe.
ALTER TABLE documento_transferencia DROP CONSTRAINT documento_transferencia_transferencia_id_key;
ALTER TABLE documento_transferencia ADD COLUMN parte VARCHAR(40);
UPDATE documento_transferencia SET parte = 'RECEBEDOR_ENTREGA';
ALTER TABLE documento_transferencia ALTER COLUMN parte SET NOT NULL;
ALTER TABLE documento_transferencia ADD COLUMN unidade_signataria_id BIGINT REFERENCES unidade_organizacional(id);
UPDATE documento_transferencia d SET unidade_signataria_id = t.unidade_destino_id
FROM transferencia t WHERE t.id = d.transferencia_id;
ALTER TABLE documento_transferencia ADD CONSTRAINT uk_documento_transferencia_parte UNIQUE (transferencia_id, parte);

-- 4. Chamado de substituição: vários bens do chamado (o chamado.item_id continua para os demais tipos).
CREATE TABLE chamado_item (
    chamado_id BIGINT NOT NULL REFERENCES chamado(id),
    item_id BIGINT NOT NULL REFERENCES item(id),
    PRIMARY KEY (chamado_id, item_id)
);
INSERT INTO chamado_item (chamado_id, item_id)
SELECT id, item_id FROM chamado WHERE item_id IS NOT NULL;

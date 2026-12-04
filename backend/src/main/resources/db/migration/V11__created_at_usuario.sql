-- O banco local já tem esta coluna (aplicada por uma V9 não versionada neste repositório,
-- ver docs/API_BACKEND_ATUAL.md). Migration idempotente para reproduzir o schema do zero.

ALTER TABLE users ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT now();

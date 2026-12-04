ALTER TABLE users ADD COLUMN email VARCHAR(160);
ALTER TABLE users ADD COLUMN telefone VARCHAR(30);
-- Preferências da interface (JSON livre, gravado pelo próprio usuário).
ALTER TABLE users ADD COLUMN preferencias TEXT;
CREATE UNIQUE INDEX IF NOT EXISTS ux_users_email ON users (LOWER(email)) WHERE email IS NOT NULL;

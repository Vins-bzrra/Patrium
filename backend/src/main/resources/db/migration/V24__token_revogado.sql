-- Tokens invalidados no logout. Guardar no banco (e não em memória) faz o logout
-- valer mesmo depois de reiniciar o container. Só o hash SHA-256 é armazenado.
CREATE TABLE token_revogado (
    hash      CHAR(64)  PRIMARY KEY,
    expira_em TIMESTAMP NOT NULL
);

CREATE INDEX idx_token_revogado_expira_em ON token_revogado (expira_em);

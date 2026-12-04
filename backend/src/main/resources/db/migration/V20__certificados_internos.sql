-- PKI interna: autoridade certificadora raiz (singleton) e um certificado por usuário,
-- usados para assinar digitalmente (PAdES) o termo de transferência.
CREATE TABLE certificado_raiz (
    id BIGINT PRIMARY KEY,
    certificado BYTEA NOT NULL,
    chave_privada BYTEA NOT NULL,
    criado_em TIMESTAMP NOT NULL,
    CONSTRAINT certificado_raiz_singleton CHECK (id = 1)
);

CREATE TABLE certificado_usuario (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL UNIQUE REFERENCES users(id),
    certificado BYTEA NOT NULL,
    chave_privada BYTEA NOT NULL,
    criado_em TIMESTAMP NOT NULL
);

-- Hash SHA-256 do PDF final assinado digitalmente (não nulo = assinado com certificado interno).
ALTER TABLE documento_transferencia ADD COLUMN hash_sha256 VARCHAR(64);

-- Permissões editáveis por papel (Administração → Permissões). ADMIN não é armazenado: tem
-- sempre acesso total, para que ninguém perca o acesso à própria tela de permissões.
CREATE TABLE permissao_papel (
    papel VARCHAR(20) NOT NULL,
    modulo VARCHAR(30) NOT NULL,
    habilitado BOOLEAN NOT NULL,
    PRIMARY KEY (papel, modulo)
);

-- Estado equivalente ao que estava fixo no código até aqui.
INSERT INTO permissao_papel (papel, modulo, habilitado) VALUES
    ('OPERATOR', 'INVENTARIO', TRUE),
    ('OPERATOR', 'ORGANIZACAO', TRUE),
    ('OPERATOR', 'TRANSFERENCIAS', TRUE),
    ('OPERATOR', 'CHAMADOS', TRUE),
    ('OPERATOR', 'RELATORIOS', TRUE),
    ('OPERATOR', 'AUDITORIA', TRUE),
    ('USER', 'CHAMADOS', TRUE);

-- Parâmetros operacionais (Administração → Parâmetros).
CREATE TABLE parametro (
    chave VARCHAR(60) PRIMARY KEY,
    valor VARCHAR(255) NOT NULL
);

INSERT INTO parametro (chave, valor) VALUES
    ('EMPRESA_NOME', 'HubStock'),
    ('UPLOAD_TAMANHO_MAX_MB', '10'),
    ('UPLOAD_MAX_IMAGENS', '20'),
    ('EMPRESTIMO_PRAZO_DIAS', '15');

-- Chamados favoritos por usuário (antes guardados só no navegador).
CREATE TABLE chamado_favorito (
    usuario_id BIGINT NOT NULL REFERENCES users(id),
    chamado_id BIGINT NOT NULL REFERENCES chamado(id),
    criado_em TIMESTAMP NOT NULL DEFAULT now(),
    PRIMARY KEY (usuario_id, chamado_id)
);

-- Empréstimo com data e devolução prevista, para identificar empréstimos vencidos.
ALTER TABLE item ADD COLUMN emprestimo_data TIMESTAMP;
ALTER TABLE item ADD COLUMN emprestimo_devolucao_prevista DATE;

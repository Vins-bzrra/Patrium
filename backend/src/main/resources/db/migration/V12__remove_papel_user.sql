-- O papel USER foi eliminado (não tinha nenhuma permissão e o frontend não o distingue de
-- OPERATOR). Usuários existentes com esse papel passam a OPERATOR.

UPDATE users SET user_role = 'OPERATOR' WHERE user_role = 'USER';

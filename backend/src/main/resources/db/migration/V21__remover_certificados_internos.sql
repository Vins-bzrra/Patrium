-- Reverte a V20: a PKI interna foi descartada em favor de um selo de integridade por hash
-- simples (ver backend/docs/HISTORICO_ASSINATURA_PKI_DESCARTADA.md). A coluna hash_sha256 em
-- documento_transferencia é reaproveitada, não removida.
DROP TABLE IF EXISTS certificado_usuario;
DROP TABLE IF EXISTS certificado_raiz;

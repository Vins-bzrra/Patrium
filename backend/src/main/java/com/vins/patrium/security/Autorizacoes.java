package com.vins.patrium.security;

/**
 * Nomes de permissão usados em @PreAuthorize. Mantidos como constantes de String (e não enum)
 * porque são referenciados dentro de expressões SpEL nas anotações, que exigem literais.
 */
public final class Autorizacoes {

	public static final String ITEM_CREATE = "ITEM_CREATE";
	public static final String ITEM_UPDATE = "ITEM_UPDATE";
	public static final String ITEM_DISPOSE = "ITEM_DISPOSE";

	public static final String CATEGORIA_MANAGE = "CATEGORIA_MANAGE";

	public static final String UNIDADE_MANAGE = "UNIDADE_MANAGE";
	public static final String LOCALIZACAO_MANAGE = "LOCALIZACAO_MANAGE";

	public static final String TRANSFERENCIA_CREATE = "TRANSFERENCIA_CREATE";
	public static final String TRANSFERENCIA_APROVAR = "TRANSFERENCIA_APROVAR";
	public static final String TRANSFERENCIA_ENVIAR = "TRANSFERENCIA_ENVIAR";
	public static final String TRANSFERENCIA_RECEBER = "TRANSFERENCIA_RECEBER";
	public static final String TRANSFERENCIA_CANCELAR = "TRANSFERENCIA_CANCELAR";

	public static final String CHAMADO_CREATE = "CHAMADO_CREATE";
	public static final String CHAMADO_UPDATE = "CHAMADO_UPDATE";
	public static final String CHAMADO_ENCERRADOS_VIEW = "CHAMADO_ENCERRADOS_VIEW";

	public static final String USUARIO_MANAGE = "USUARIO_MANAGE";

	public static final String AUDITORIA_VIEW = "AUDITORIA_VIEW";

	public static final String RELATORIO_VIEW = "RELATORIO_VIEW";

	/** Acesso às áreas internas (inventário, organização, transferências, auditoria…). Usuários externos não têm. */
	public static final String ACESSO_INTERNO = "ACESSO_INTERNO";

	private Autorizacoes() {
	}
}

package com.vins.patrium.security;

import java.util.Set;

/**
 * Módulos que podem ser habilitados/desabilitados por papel em Administração → Permissões.
 * Cada módulo concede as autorizações de escrita (ou de consulta restrita) do seu domínio.
 */
public enum ModuloSistema {

	INVENTARIO("Inventário", "Cadastrar, editar, movimentar e dar baixa em itens",
			Set.of(Autorizacoes.ITEM_CREATE, Autorizacoes.ITEM_UPDATE, Autorizacoes.ITEM_DISPOSE)),
	ORGANIZACAO("Organização", "Gerenciar unidades, localizações e categorias",
			Set.of(Autorizacoes.UNIDADE_MANAGE, Autorizacoes.LOCALIZACAO_MANAGE, Autorizacoes.CATEGORIA_MANAGE)),
	TRANSFERENCIAS("Transferências", "Solicitar, aprovar, enviar, receber e cancelar transferências",
			Set.of(Autorizacoes.TRANSFERENCIA_CREATE, Autorizacoes.TRANSFERENCIA_APROVAR, Autorizacoes.TRANSFERENCIA_ENVIAR,
					Autorizacoes.TRANSFERENCIA_RECEBER, Autorizacoes.TRANSFERENCIA_CANCELAR)),
	CHAMADOS("Chamados", "Abrir chamados (e, para a equipe interna, atendê-los)",
			Set.of(Autorizacoes.CHAMADO_CREATE, Autorizacoes.CHAMADO_UPDATE)),
	RELATORIOS("Relatórios", "Consultar e exportar relatórios", Set.of(Autorizacoes.RELATORIO_VIEW)),
	AUDITORIA("Auditoria", "Consultar a trilha de auditoria", Set.of(Autorizacoes.AUDITORIA_VIEW));

	private final String nome;
	private final String descricao;
	private final Set<String> autorizacoes;

	ModuloSistema(String nome, String descricao, Set<String> autorizacoes) {
		this.nome = nome;
		this.descricao = descricao;
		this.autorizacoes = autorizacoes;
	}

	public String getNome() {
		return nome;
	}

	public String getDescricao() {
		return descricao;
	}

	public Set<String> getAutorizacoes() {
		return autorizacoes;
	}
}

package com.vins.patrium.security;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vins.patrium.entity.AcaoAuditoria;
import com.vins.patrium.entity.UserRole;
import com.vins.patrium.entity.Users;
import com.vins.patrium.service.AuditoriaService;

/**
 * Ponto único de decisão sobre "quem pode o quê". A matriz papel × módulo vem do banco
 * (tabela permissao_papel) e fica em cache, recarregado a cada alteração.
 *
 * Regras fixas, que não dependem da matriz:
 * - ADMIN tem sempre todos os módulos, mais USUARIO_MANAGE e CHAMADO_ENCERRADOS_VIEW;
 * - OPERATOR e ADMIN têm ACESSO_INTERNO (consultas das áreas internas);
 * - USER (cliente externo) só pode ter o módulo CHAMADOS, que para ele significa apenas abrir chamados.
 */
@Service
public class PermissaoService {

	private final JdbcTemplate jdbc;
	private final AuditoriaService auditoriaService;
	private volatile Map<UserRole, Set<ModuloSistema>> modulosPorPapel;

	public PermissaoService(JdbcTemplate jdbc, AuditoriaService auditoriaService) {
		this.jdbc = jdbc;
		this.auditoriaService = auditoriaService;
	}

	public Set<String> autorizacoesDe(UserRole papel) {
		Set<String> autorizacoes = new HashSet<>();
		if (papel == UserRole.ADMIN) {
			for (ModuloSistema m : ModuloSistema.values()) {
				autorizacoes.addAll(m.getAutorizacoes());
			}
			autorizacoes.add(Autorizacoes.USUARIO_MANAGE);
			autorizacoes.add(Autorizacoes.CHAMADO_ENCERRADOS_VIEW);
			autorizacoes.add(Autorizacoes.ACESSO_INTERNO);
			return autorizacoes;
		}
		for (ModuloSistema m : modulosDe(papel)) {
			autorizacoes.addAll(m.getAutorizacoes());
		}
		if (papel == UserRole.USER) {
			autorizacoes.remove(Autorizacoes.CHAMADO_UPDATE);
		} else {
			autorizacoes.add(Autorizacoes.ACESSO_INTERNO);
		}
		return autorizacoes;
	}

	public Set<ModuloSistema> modulosDe(UserRole papel) {
		if (papel == UserRole.ADMIN) {
			return EnumSet.allOf(ModuloSistema.class);
		}
		return carregar().getOrDefault(papel, EnumSet.noneOf(ModuloSistema.class));
	}

	public List<Map<String, Object>> matriz() {
		List<Map<String, Object>> papeis = new ArrayList<>();
		for (UserRole papel : UserRole.values()) {
			Set<ModuloSistema> ativos = modulosDe(papel);
			Map<String, Boolean> modulos = new LinkedHashMap<>();
			for (ModuloSistema m : ModuloSistema.values()) {
				modulos.put(m.name(), ativos.contains(m));
			}
			Map<String, Object> linha = new LinkedHashMap<>();
			linha.put("papel", papel.name());
			linha.put("modulos", modulos);
			linha.put("modulosEditaveis", modulosEditaveis(papel).stream().map(Enum::name).toList());
			papeis.add(linha);
		}
		return papeis;
	}

	@Transactional
	public void atualizar(UserRole papel, Map<String, Boolean> modulos, Users ator) {
		Set<ModuloSistema> editaveis = modulosEditaveis(papel);
		if (editaveis.isEmpty()) {
			throw new IllegalArgumentException("As permissões do papel " + papel + " não podem ser alteradas.");
		}

		Set<ModuloSistema> antes = modulosDe(papel);
		for (Map.Entry<String, Boolean> entrada : modulos.entrySet()) {
			ModuloSistema modulo;
			try {
				modulo = ModuloSistema.valueOf(entrada.getKey());
			} catch (IllegalArgumentException e) {
				throw new IllegalArgumentException("Módulo inválido: " + entrada.getKey());
			}
			if (!editaveis.contains(modulo)) {
				throw new IllegalArgumentException("O módulo " + modulo.getNome() + " não pode ser alterado para o papel " + papel + ".");
			}
			boolean habilitado = Boolean.TRUE.equals(entrada.getValue());
			int atualizados = jdbc.update("UPDATE permissao_papel SET habilitado = ? WHERE papel = ? AND modulo = ?",
					habilitado, papel.name(), modulo.name());
			if (atualizados == 0) {
				jdbc.update("INSERT INTO permissao_papel (papel, modulo, habilitado) VALUES (?, ?, ?)",
						papel.name(), modulo.name(), habilitado);
			}
		}
		modulosPorPapel = null;

		Set<ModuloSistema> depois = modulosDe(papel);
		auditoriaService.registrar("Permissao", 0L, AcaoAuditoria.ATUALIZACAO, ator, nomes(antes), nomes(depois),
				"Permissões do papel " + papel + " alteradas");
	}

	private Set<ModuloSistema> modulosEditaveis(UserRole papel) {
		return switch (papel) {
			case ADMIN -> EnumSet.noneOf(ModuloSistema.class);
			case USER -> EnumSet.of(ModuloSistema.CHAMADOS);
			case OPERATOR -> EnumSet.allOf(ModuloSistema.class);
		};
	}

	private Map<UserRole, Set<ModuloSistema>> carregar() {
		Map<UserRole, Set<ModuloSistema>> atual = modulosPorPapel;
		if (atual != null) {
			return atual;
		}
		Map<UserRole, Set<ModuloSistema>> novo = new EnumMap<>(UserRole.class);
		jdbc.query("SELECT papel, modulo FROM permissao_papel WHERE habilitado", rs -> {
			try {
				UserRole papel = UserRole.valueOf(rs.getString("papel"));
				ModuloSistema modulo = ModuloSistema.valueOf(rs.getString("modulo"));
				novo.computeIfAbsent(papel, p -> EnumSet.noneOf(ModuloSistema.class)).add(modulo);
			} catch (IllegalArgumentException ignorado) {
				// Linha com papel/módulo que não existe mais no código: ignorada.
			}
		});
		modulosPorPapel = novo;
		return novo;
	}

	private static String nomes(Set<ModuloSistema> modulos) {
		String texto = String.join(", ", modulos.stream().map(ModuloSistema::getNome).toList());
		return texto.isEmpty() ? "Nenhum" : texto;
	}
}

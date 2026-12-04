package com.vins.patrium.service;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.vins.patrium.entity.Users;

/** Chamados favoritados por cada usuário (tabela chamado_favorito). */
@Service
public class FavoritoService {

	private final JdbcTemplate jdbc;
	private final ChamadoService chamadoService;

	public FavoritoService(JdbcTemplate jdbc, ChamadoService chamadoService) {
		this.jdbc = jdbc;
		this.chamadoService = chamadoService;
	}

	/** Ids dos chamados favoritos, mais recentes primeiro; só os que o usuário ainda pode ver. */
	public List<Long> listar(Users user) {
		List<Long> ids = jdbc.queryForList(
				"SELECT f.chamado_id FROM chamado_favorito f JOIN chamado c ON c.id = f.chamado_id "
						+ "WHERE f.usuario_id = ? ORDER BY f.criado_em DESC",
				Long.class, user.getId());
		return ids.stream().filter(id -> {
			try {
				chamadoService.buscarVisivel(id, user);
				return true;
			} catch (RuntimeException e) {
				return false;
			}
		}).toList();
	}

	public void adicionar(Long chamadoId, Users user) {
		chamadoService.buscarVisivel(chamadoId, user);
		jdbc.update("INSERT INTO chamado_favorito (usuario_id, chamado_id) VALUES (?, ?) ON CONFLICT DO NOTHING",
				user.getId(), chamadoId);
	}

	public void remover(Long chamadoId, Users user) {
		jdbc.update("DELETE FROM chamado_favorito WHERE usuario_id = ? AND chamado_id = ?", user.getId(), chamadoId);
	}
}

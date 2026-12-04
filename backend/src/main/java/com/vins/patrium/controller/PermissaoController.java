package com.vins.patrium.controller;

import java.util.Arrays;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.vins.patrium.entity.UserRole;
import com.vins.patrium.entity.Users;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.security.ModuloSistema;
import com.vins.patrium.security.PermissaoService;
import com.vins.patrium.service.UsersService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/permissoes")
@AllArgsConstructor
@PreAuthorize("hasAuthority('" + Autorizacoes.USUARIO_MANAGE + "')")
public class PermissaoController {

	private PermissaoService service;
	private UsersService userService;

	@GetMapping
	public ResponseEntity<?> matriz() {
		return ResponseEntity.ok(Map.of(
				"modulos", Arrays.stream(ModuloSistema.values())
						.map(m -> Map.of("codigo", m.name(), "nome", m.getNome(), "descricao", m.getDescricao()))
						.toList(),
				"papeis", service.matriz()));
	}

	@PutMapping("/{papel}")
	public ResponseEntity<?> atualizar(@PathVariable String papel, @RequestBody Map<String, Boolean> modulos,
			@RequestHeader("Authorization") String token) {
		try {
			Users ator = userService.getUserFromToken(token);
			service.atualizar(UserRole.valueOf(papel), modulos, ator);
			return matriz();
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}
}

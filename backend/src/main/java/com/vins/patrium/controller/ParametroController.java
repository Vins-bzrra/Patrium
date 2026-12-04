package com.vins.patrium.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.vins.patrium.dto.ParametrosDTO;
import com.vins.patrium.entity.Users;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.service.ParametroService;
import com.vins.patrium.service.UsersService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/parametros")
@AllArgsConstructor
public class ParametroController {

	private ParametroService service;
	private UsersService userService;

	@GetMapping
	public ResponseEntity<?> obter() {
		return ResponseEntity.ok(service.obter());
	}

	@PutMapping
	@PreAuthorize("hasAuthority('" + Autorizacoes.USUARIO_MANAGE + "')")
	public ResponseEntity<?> atualizar(@RequestBody ParametrosDTO dto, @RequestHeader("Authorization") String token) {
		try {
			Users ator = userService.getUserFromToken(token);
			return ResponseEntity.ok(service.atualizar(dto, ator));
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}
}

package com.vins.patrium.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.vins.patrium.entity.Users;
import com.vins.patrium.service.BuscaService;
import com.vins.patrium.service.NotificacaoService;
import com.vins.patrium.service.UsersService;

import lombok.AllArgsConstructor;

/** Notificações e busca global: abertos a qualquer autenticado, filtrados pelo papel do usuário. */
@RestController
@RequestMapping("/api")
@AllArgsConstructor
public class NotificacaoBuscaController {

	private NotificacaoService notificacaoService;
	private BuscaService buscaService;
	private UsersService userService;

	@GetMapping("/notificacoes")
	public ResponseEntity<?> notificacoes(@RequestHeader("Authorization") String token) {
		Users user = userService.getUserFromToken(token);
		return ResponseEntity.ok(notificacaoService.para(user));
	}

	@GetMapping("/busca")
	public ResponseEntity<?> buscar(@RequestParam(value = "q", required = false) String q,
			@RequestHeader("Authorization") String token) {
		Users user = userService.getUserFromToken(token);
		return ResponseEntity.ok(buscaService.buscar(q, user));
	}
}

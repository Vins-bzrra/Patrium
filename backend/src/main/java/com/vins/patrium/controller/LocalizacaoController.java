package com.vins.patrium.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.vins.patrium.dto.LocalizacaoDTO;
import com.vins.patrium.dto.resposta.LocalizacaoRespostaDTO;
import com.vins.patrium.entity.Localizacao;
import com.vins.patrium.entity.Users;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.service.LocalizacaoService;
import com.vins.patrium.service.UsersService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/localizacao")
@AllArgsConstructor
public class LocalizacaoController {

	private LocalizacaoService service;
	private UsersService userService;

	@GetMapping
	public ResponseEntity<?> listar(
			@RequestParam(value = "incluirInativas", required = false, defaultValue = "false") boolean incluirInativas) {
		try {
			List<LocalizacaoRespostaDTO> localizacoes = service.listarTodas(incluirInativas).stream()
					.map(LocalizacaoRespostaDTO::de).toList();
			return ResponseEntity.ok(localizacoes);
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao listar localizações");
		}
	}

	@PostMapping
	@PreAuthorize("hasAuthority('" + Autorizacoes.LOCALIZACAO_MANAGE + "')")
	public ResponseEntity<?> criar(@RequestBody LocalizacaoDTO dto, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			Localizacao localizacao = service.criar(dto, user);
			return ResponseEntity.ok(LocalizacaoRespostaDTO.de(localizacao));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao criar localização: " + e.getMessage());
		}
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('" + Autorizacoes.LOCALIZACAO_MANAGE + "')")
	public ResponseEntity<?> atualizar(@PathVariable Long id, @RequestBody LocalizacaoDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			Localizacao localizacao = service.atualizar(id, dto, user);
			return ResponseEntity.ok(LocalizacaoRespostaDTO.de(localizacao));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao atualizar localização: " + e.getMessage());
		}
	}

	@PatchMapping("/{id}/inativar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.LOCALIZACAO_MANAGE + "')")
	public ResponseEntity<?> inativar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			service.inativar(id, user);
			return ResponseEntity.ok(null);
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao inativar localização: " + e.getMessage());
		}
	}

	@PatchMapping("/{id}/reativar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.LOCALIZACAO_MANAGE + "')")
	public ResponseEntity<?> reativar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			Localizacao localizacao = service.reativar(id, user);
			return ResponseEntity.ok(LocalizacaoRespostaDTO.de(localizacao));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao reativar localização: " + e.getMessage());
		}
	}
}

package com.vins.patrium.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.vins.patrium.dto.CategoriaItemDTO;
import com.vins.patrium.dto.resposta.CategoriaItemRespostaDTO;
import com.vins.patrium.entity.CategoriaItem;
import com.vins.patrium.entity.Users;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.service.CategoriaItemService;
import com.vins.patrium.service.UsersService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/categoria-item")
@AllArgsConstructor
public class CategoriaItemController {

	private CategoriaItemService service;
	private UsersService userService;

	@GetMapping
	public ResponseEntity<?> listar(
			@RequestParam(value = "incluirInativas", required = false, defaultValue = "false") boolean incluirInativas) {
		try {
			List<CategoriaItemRespostaDTO> categorias = service.listarTodas(incluirInativas).stream()
					.map(CategoriaItemRespostaDTO::de).toList();
			return ResponseEntity.ok(categorias);
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao listar categorias");
		}
	}

	@PostMapping
	@PreAuthorize("hasAuthority('" + Autorizacoes.CATEGORIA_MANAGE + "')")
	public ResponseEntity<?> criar(@RequestBody CategoriaItemDTO dto, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			CategoriaItem categoria = service.criar(dto, user);
			return ResponseEntity.ok(CategoriaItemRespostaDTO.de(categoria));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao criar categoria: " + e.getMessage());
		}
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('" + Autorizacoes.CATEGORIA_MANAGE + "')")
	public ResponseEntity<?> atualizar(@PathVariable Long id, @RequestBody CategoriaItemDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			CategoriaItem categoria = service.atualizar(id, dto, user);
			return ResponseEntity.ok(CategoriaItemRespostaDTO.de(categoria));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao atualizar categoria: " + e.getMessage());
		}
	}

	@PatchMapping("/{id}/inativar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.CATEGORIA_MANAGE + "')")
	public ResponseEntity<?> inativar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			service.inativar(id, user);
			return ResponseEntity.ok(null);
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao inativar categoria: " + e.getMessage());
		}
	}

	@PatchMapping("/{id}/reativar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.CATEGORIA_MANAGE + "')")
	public ResponseEntity<?> reativar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			CategoriaItem categoria = service.reativar(id, user);
			return ResponseEntity.ok(CategoriaItemRespostaDTO.de(categoria));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao reativar categoria: " + e.getMessage());
		}
	}
}

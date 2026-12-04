package com.vins.patrium.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.vins.patrium.dto.UnidadeOrganizacionalDTO;
import com.vins.patrium.dto.resposta.UnidadeOrganizacionalRespostaDTO;
import com.vins.patrium.entity.UnidadeOrganizacional;
import com.vins.patrium.entity.Users;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.service.UnidadeOrganizacionalService;
import com.vins.patrium.service.UsersService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/unidade-organizacional")
@AllArgsConstructor
public class UnidadeOrganizacionalController {

	private UnidadeOrganizacionalService service;
	private UsersService userService;

	@GetMapping
	public ResponseEntity<?> listar(
			@RequestParam(value = "incluirInativas", required = false, defaultValue = "true") boolean incluirInativas) {
		try {
			List<UnidadeOrganizacionalRespostaDTO> unidades = service.listarTodas(incluirInativas).stream()
					.map(UnidadeOrganizacionalRespostaDTO::de).toList();
			return ResponseEntity.ok(unidades);
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao listar unidades");
		}
	}

	@GetMapping("/{id}")
	public ResponseEntity<?> buscar(@PathVariable Long id) {
		try {
			UnidadeOrganizacional unidade = service.buscarPorId(id);
			return ResponseEntity.ok(UnidadeOrganizacionalRespostaDTO.de(unidade));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
		}
	}

	@GetMapping("/raizes")
	public ResponseEntity<?> listarRaizes() {
		try {
			List<UnidadeOrganizacionalRespostaDTO> raizes = service.listarRaizes().stream()
					.map(UnidadeOrganizacionalRespostaDTO::de).toList();
			return ResponseEntity.ok(raizes);
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao listar unidades");
		}
	}

	@GetMapping("/{id}/subunidades")
	public ResponseEntity<?> listarSubunidades(@PathVariable Long id) {
		try {
			List<UnidadeOrganizacionalRespostaDTO> subunidades = service.listarSubunidades(id).stream()
					.map(UnidadeOrganizacionalRespostaDTO::de).toList();
			return ResponseEntity.ok(subunidades);
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao listar subunidades");
		}
	}

	@PostMapping
	@PreAuthorize("hasAuthority('" + Autorizacoes.UNIDADE_MANAGE + "')")
	public ResponseEntity<?> criar(@RequestBody UnidadeOrganizacionalDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			UnidadeOrganizacional unidade = service.criar(dto, user);
			return ResponseEntity.ok(UnidadeOrganizacionalRespostaDTO.de(unidade));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao criar unidade: " + e.getMessage());
		}
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('" + Autorizacoes.UNIDADE_MANAGE + "')")
	public ResponseEntity<?> atualizar(@PathVariable Long id, @RequestBody UnidadeOrganizacionalDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			UnidadeOrganizacional unidade = service.atualizar(id, dto, user);
			return ResponseEntity.ok(UnidadeOrganizacionalRespostaDTO.de(unidade));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao atualizar unidade: " + e.getMessage());
		}
	}

	@PatchMapping("/{id}/inativar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.UNIDADE_MANAGE + "')")
	public ResponseEntity<?> inativar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			service.inativar(id, user);
			return ResponseEntity.ok(null);
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao inativar unidade: " + e.getMessage());
		}
	}

	@PatchMapping("/{id}/reativar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.UNIDADE_MANAGE + "')")
	public ResponseEntity<?> reativar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			UnidadeOrganizacional unidade = service.reativar(id, user);
			return ResponseEntity.ok(UnidadeOrganizacionalRespostaDTO.de(unidade));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao reativar unidade: " + e.getMessage());
		}
	}
}

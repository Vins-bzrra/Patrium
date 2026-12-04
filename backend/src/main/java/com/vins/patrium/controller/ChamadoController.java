package com.vins.patrium.controller;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.vins.patrium.dto.ChamadoCreateDTO;
import com.vins.patrium.dto.ComentarioChamadoDTO;
import com.vins.patrium.dto.MotivoDTO;
import com.vins.patrium.dto.resposta.MontadorResposta;
import com.vins.patrium.dto.resposta.ComentarioChamadoRespostaDTO;
import com.vins.patrium.dto.resposta.PaginaRespostaDTO;
import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.Users;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.service.ChamadoService;
import com.vins.patrium.service.FavoritoService;
import com.vins.patrium.service.UsersService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/chamado")
@AllArgsConstructor
public class ChamadoController {

	private ChamadoService service;
	private UsersService userService;
	private MontadorResposta montador;
	private FavoritoService favoritoService;

	@PostMapping
	@PreAuthorize("hasAuthority('" + Autorizacoes.CHAMADO_CREATE + "')")
	public ResponseEntity<?> abrir(@RequestBody ChamadoCreateDTO dto, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.chamado(service.abrir(dto, user)));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao abrir chamado: " + e.getMessage());
		}
	}

	@GetMapping
	public ResponseEntity<?> listarTodos(@RequestHeader("Authorization") String token) {
		Users user = userService.getUserFromToken(token);
		return ResponseEntity.ok(montador.chamados(service.listarVisiveis(user)));
	}

	/** Paginado e filtrado no backend; favoritos=true restringe aos favoritos do usuário. */
	@GetMapping("/pagina")
	public ResponseEntity<?> pagina(@RequestParam Map<String, String> filtros,
			@RequestParam(value = "page", defaultValue = "1") int page,
			@RequestParam(value = "size", defaultValue = "25") int size,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			List<Long> somenteIds = "true".equals(filtros.get("favoritos")) ? favoritoService.listar(user) : null;
			Page<Chamado> resultado = service.paginar(user, filtros, somenteIds, page, size);
			return ResponseEntity.ok(new PaginaRespostaDTO<>(montador.chamados(resultado.getContent()), page,
					resultado.getSize(), resultado.getTotalElements(), Math.max(1, resultado.getTotalPages()),
					service.totalVisivel(user)));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Filtro inválido: " + e.getMessage());
		}
	}

	/** Itens para o formulário de novo chamado (cliente externo: só os da unidade dele). */
	@GetMapping("/itens")
	public ResponseEntity<?> itensParaChamado(@RequestParam(value = "q", required = false) String q,
			@RequestParam(value = "unidadeId", required = false) Long unidadeId,
			@RequestHeader("Authorization") String token) {
		Users user = userService.getUserFromToken(token);
		return ResponseEntity.ok(service.itensParaChamado(user, q, unidadeId).stream()
				.map(com.vins.patrium.dto.resposta.ItemRespostaDTO::de).toList());
	}

	@GetMapping("/favoritos")
	public ResponseEntity<?> favoritos(@RequestHeader("Authorization") String token) {
		return ResponseEntity.ok(favoritoService.listar(userService.getUserFromToken(token)));
	}

	@PutMapping("/{id}/favorito")
	public ResponseEntity<?> favoritar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			favoritoService.adicionar(id, userService.getUserFromToken(token));
			return ResponseEntity.noContent().build();
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
		}
	}

	@DeleteMapping("/{id}/favorito")
	public ResponseEntity<?> desfavoritar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		favoritoService.remover(id, userService.getUserFromToken(token));
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/{id}")
	public ResponseEntity<?> buscar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.chamado(service.buscarVisivel(id, user)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
		}
	}

	@GetMapping("/{id}/comentarios")
	public ResponseEntity<?> comentarios(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(service.listarComentarios(id, user).stream().map(ComentarioChamadoRespostaDTO::de).toList());
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
		}
	}

	@GetMapping("/abertos")
	@PreAuthorize("hasAuthority('" + Autorizacoes.CHAMADO_UPDATE + "')")
	public ResponseEntity<?> listarAbertos() {
		return ResponseEntity.ok(montador.chamados(service.listarAbertos()));
	}

	@GetMapping("/encerrados")
	@PreAuthorize("hasAuthority('" + Autorizacoes.CHAMADO_ENCERRADOS_VIEW + "')")
	public ResponseEntity<?> listarEncerrados() {
		return ResponseEntity.ok(montador.chamados(service.listarEncerrados()));
	}

	@PatchMapping("/{id}/atribuir/{responsavelId}")
	@PreAuthorize("hasAuthority('" + Autorizacoes.CHAMADO_UPDATE + "')")
	public ResponseEntity<?> atribuir(@PathVariable Long id, @PathVariable Long responsavelId,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.chamado(service.atribuir(id, responsavelId, user)));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PostMapping("/{id}/iniciar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.CHAMADO_UPDATE + "')")
	public ResponseEntity<?> iniciar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.chamado(service.iniciar(id, user)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/aguardar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.CHAMADO_UPDATE + "')")
	public ResponseEntity<?> aguardar(@PathVariable Long id, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.chamado(service.aguardar(id, user)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/resolver")
	@PreAuthorize("hasAuthority('" + Autorizacoes.CHAMADO_UPDATE + "')")
	public ResponseEntity<?> resolver(@PathVariable Long id, @RequestBody MotivoDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.chamado(service.resolver(id, dto.getTexto(), user)));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/fechar")
	@PreAuthorize("hasAnyAuthority('" + Autorizacoes.CHAMADO_UPDATE + "', '" + Autorizacoes.CHAMADO_CREATE + "')")
	public ResponseEntity<?> fechar(@PathVariable Long id, @RequestBody MotivoDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.chamado(service.fechar(id, dto.getTexto(), user, podeAtualizar())));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/reabrir")
	@PreAuthorize("hasAnyAuthority('" + Autorizacoes.CHAMADO_UPDATE + "', '" + Autorizacoes.CHAMADO_CREATE + "')")
	public ResponseEntity<?> reabrir(@PathVariable Long id, @RequestBody MotivoDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.chamado(service.reabrir(id, dto.getTexto(), user, podeAtualizar())));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/cancelar")
	@PreAuthorize("hasAnyAuthority('" + Autorizacoes.CHAMADO_UPDATE + "', '" + Autorizacoes.CHAMADO_CREATE + "')")
	public ResponseEntity<?> cancelar(@PathVariable Long id, @RequestBody MotivoDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.chamado(service.cancelar(id, dto.getTexto(), user, podeAtualizar())));
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
		}
	}

	@PostMapping("/{id}/comentarios")
	public ResponseEntity<?> comentar(@PathVariable Long id, @RequestBody ComentarioChamadoDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(montador.chamado(service.comentar(id, dto.getTexto(), user)));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	/** Quem não tem CHAMADO_UPDATE só pode fechar, reabrir ou cancelar os próprios chamados (regras no service). */
	private static boolean podeAtualizar() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		return auth != null && auth.getAuthorities().stream()
				.anyMatch(a -> Autorizacoes.CHAMADO_UPDATE.equals(a.getAuthority()));
	}
}

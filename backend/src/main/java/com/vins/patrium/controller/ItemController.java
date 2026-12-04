package com.vins.patrium.controller;

import java.time.LocalDateTime;
import java.util.List;

import com.vins.patrium.dto.BaixaItemDTO;
import com.vins.patrium.dto.ItemDTO;
import com.vins.patrium.dto.ResponsavelItemDTO;
import com.vins.patrium.dto.resposta.AlteracaoItemRespostaDTO;
import com.vins.patrium.dto.resposta.ItemDetailRespostaDTO;
import com.vins.patrium.dto.resposta.ItemRespostaDTO;
import com.vins.patrium.dto.resposta.MovimentacaoRespostaDTO;
import com.vins.patrium.entity.Item;
import com.vins.patrium.entity.Users;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.service.ItemService;
import com.vins.patrium.service.UsersService;
import lombok.AllArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/item")
@AllArgsConstructor
public class ItemController {

	private ItemService service;
	private UsersService userService;

	@GetMapping("/permission")
	public ResponseEntity<?> checkPermission(@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(user.getUserRole());
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Usuário não autorizado");
		}
	}

	@PostMapping("/register")
	@PreAuthorize("hasAuthority('" + Autorizacoes.ITEM_CREATE + "')")
	public ResponseEntity<?> registerItem(@RequestBody ItemDTO item, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			service.createItem(item, user);
			return ResponseEntity.ok(null);
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Cadastro de item não concluído: " + e.getMessage());
		}
	}

	@GetMapping("/pagina")
	public ResponseEntity<?> pagina(@RequestParam java.util.Map<String, String> filtros,
			@RequestParam(value = "page", defaultValue = "1") int page,
			@RequestParam(value = "size", defaultValue = "25") int size) {
		try {
			var resultado = service.paginar(filtros, page, size);
			return ResponseEntity.ok(new com.vins.patrium.dto.resposta.PaginaRespostaDTO<>(
					resultado.getContent().stream().map(ItemRespostaDTO::de).toList(), page, resultado.getSize(),
					resultado.getTotalElements(), Math.max(1, resultado.getTotalPages()), service.totalDeItens()));
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@GetMapping("/opcoes-filtro")
	public ResponseEntity<?> opcoesFiltro() {
		return ResponseEntity.ok(service.opcoesDeFiltro());
	}

	@PostMapping("/register/lote")
	@PreAuthorize("hasAuthority('" + Autorizacoes.ITEM_CREATE + "')")
	public ResponseEntity<?> registerItems(@RequestBody List<ItemDTO> itens, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			return ResponseEntity.ok(java.util.Map.of("cadastrados", service.createItems(itens, user)));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Nenhum item foi cadastrado. " + e.getMessage());
		}
	}

	@GetMapping
	public ResponseEntity<?> listar(
			@RequestParam(value = "incluirBaixados", required = false, defaultValue = "false") boolean incluirBaixados) {
		try {
			List<ItemRespostaDTO> items = service.listarTodos(incluirBaixados).stream().map(ItemRespostaDTO::de).toList();
			return ResponseEntity.ok(items);
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao listar itens");
		}
	}

	@PostMapping("/search")
	public ResponseEntity<?> searchItem(@RequestBody ItemDTO search) {
		try {
			List<ItemRespostaDTO> items = service.search(search).stream().map(ItemRespostaDTO::de).toList();
			return ResponseEntity.ok(items);
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao pesquisar por um item");
		}
	}

	@PostMapping("/{id}/baixar")
	@PreAuthorize("hasAuthority('" + Autorizacoes.ITEM_DISPOSE + "')")
	public ResponseEntity<?> baixarItem(@PathVariable Long id, @RequestBody BaixaItemDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			service.baixarItem(id, dto.getMotivo(), dto.getObservacao(), user);
			return ResponseEntity.ok(null);
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao baixar item: " + e.getMessage());
		}
	}

	@GetMapping("/id/{id}")
	public ResponseEntity<?> getItem(@PathVariable Long id) {
		try {
			Item item = service.getItem(id);
			if (item == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Item não encontrado!");
			}
			return ResponseEntity.ok(montarDetalhe(item));
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao recuperar o item!");
		}
	}

	@GetMapping("/patrimonio/{patrimonio}")
	public ResponseEntity<?> getItemByPatrimonio(@PathVariable String patrimonio) {
		try {
			Item item = service.getItemByPatrimonio(patrimonio);
			if (item == null) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Item não encontrado!");
			}
			return ResponseEntity.ok(montarDetalhe(item));
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao recuperar o item!");
		}
	}

	private ItemDetailRespostaDTO montarDetalhe(Item item) {
		List<MovimentacaoRespostaDTO> history = item.getHistoricoMovimentacoes().stream()
				.map(MovimentacaoRespostaDTO::de).toList();
		return new ItemDetailRespostaDTO(ItemRespostaDTO.de(item), history);
	}

	@GetMapping("/{id}/alteracoes")
	public ResponseEntity<?> getAlteracoes(@PathVariable Long id) {
		try {
			List<AlteracaoItemRespostaDTO> alteracoes = service.listarAlteracoes(id).stream()
					.map(AlteracaoItemRespostaDTO::de).toList();
			return ResponseEntity.ok(alteracoes);
		} catch (RuntimeException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
		}
	}

	@PatchMapping("/{id}/responsavel")
	public ResponseEntity<?> setResponsavelAtual(@PathVariable Long id, @RequestBody ResponsavelItemDTO dto,
			@RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			Item item = service.atualizarResponsavelAtual(id, dto.getTexto(), dto.getTipo(), user);
			return ResponseEntity.ok(ItemRespostaDTO.de(item));
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao atualizar responsável: " + e.getMessage());
		}
	}

	@GetMapping("/quantity")
	public ResponseEntity<?> quantityItems(@RequestParam("unidadeId") Long unidadeId,
			@RequestParam(value = "localizacaoId", required = false) Long localizacaoId) {
		try {
			if (localizacaoId == null) {
				return ResponseEntity.ok(service.getItemQuantityByClient(unidadeId));
			} else {
				return ResponseEntity.ok(service.getItemQuantity(unidadeId, localizacaoId));
			}
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao obter a quantidade de itens na unidade");
		}
	}

	@PostMapping("/update")
	@PreAuthorize("hasAuthority('" + Autorizacoes.ITEM_UPDATE + "')")
	public ResponseEntity<?> updateInfo(@RequestBody ItemDTO item, @RequestHeader("Authorization") String token) {
		try {
			Users user = userService.getUserFromToken(token);
			service.updateItem(item, user);

			return ResponseEntity.ok(null);

		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Falha ao atualizar item! " + e.getMessage());
		}
	}

	@GetMapping("/moviment-report")
	public ResponseEntity<?> MovimentReport(
			@RequestParam("startDate") @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime startDate,
			@RequestParam("endDate") @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime endDate) {
		try {
			byte[] reportData = service.generateMovimentReport(startDate, endDate);

			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_PDF); // Defina o tipo de conteúdo apropriado para o seu caso,
																// como PDF

			return ResponseEntity.ok().headers(headers).body(reportData);
		} catch (RuntimeException e) {
			return ResponseEntity.internalServerError().body(e.getMessage());
		}
	}

	@GetMapping("/change-report")
	public ResponseEntity<?> ChangesReport(
			@RequestParam("startDate") @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime startDate,
			@RequestParam("endDate") @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime endDate) {
		try {
			byte[] reportData = service.generateChangeReport(startDate, endDate);

			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_PDF);

			return ResponseEntity.ok().headers(headers).body(reportData);
		} catch (RuntimeException e) {
			return ResponseEntity.internalServerError().body(e.getMessage());
		}
	}

	@GetMapping("/quantity-report")
	public ResponseEntity<?> QuantityDetailedReport(@RequestParam("unidadeId") Long unidadeId,
			@RequestParam("localizacaoId") Long localizacaoId) {
		try {
			return ResponseEntity.ok(service.getQuantityDetailed(unidadeId, localizacaoId));
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Falha ao obter o quantitativo detalhado de itens");
		}
	}

}

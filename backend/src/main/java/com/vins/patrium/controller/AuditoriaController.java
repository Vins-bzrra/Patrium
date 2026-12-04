package com.vins.patrium.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.vins.patrium.dto.resposta.AuditEntryRespostaDTO;
import com.vins.patrium.dto.resposta.PaginaRespostaDTO;
import com.vins.patrium.entity.EventoAuditoria;
import com.vins.patrium.entity.Item;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.service.AuditoriaService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/auditoria")
@AllArgsConstructor
public class AuditoriaController {

	private AuditoriaService service;
	private ItemRepository itemRepository;

	/** Feed de atividade recente, disponível a qualquer usuário autenticado (sem AUDITORIA_VIEW). */
	@GetMapping("/recentes")
	public ResponseEntity<?> recentes(@RequestParam(value = "limite", defaultValue = "20") int limite) {
		return ResponseEntity.ok(respostas(service.recentes(limite)));
	}

	@GetMapping("/entidade")
	@PreAuthorize("hasAuthority('" + Autorizacoes.AUDITORIA_VIEW + "')")
	public ResponseEntity<?> historicoDaEntidade(@RequestParam String tipo, @RequestParam Long id) {
		return ResponseEntity.ok(respostas(service.historicoDaEntidade(tipo, id)));
	}

	@GetMapping("/periodo")
	@PreAuthorize("hasAuthority('" + Autorizacoes.AUDITORIA_VIEW + "')")
	public ResponseEntity<?> porPeriodo(
			@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime inicio,
			@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime fim) {
		return ResponseEntity.ok(respostas(service.porPeriodo(inicio, fim)));
	}

	/** Auditoria paginada e filtrada no banco (tela Auditoria). */
	@GetMapping("/pagina")
	@PreAuthorize("hasAuthority('" + Autorizacoes.AUDITORIA_VIEW + "')")
	public ResponseEntity<?> pagina(
			@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime inicio,
			@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime fim,
			@RequestParam(value = "tipo", required = false) String tipo,
			@RequestParam(value = "id", required = false) Long id,
			@RequestParam(value = "acao", required = false) String acao,
			@RequestParam(value = "ator", required = false) String ator,
			@RequestParam(value = "page", defaultValue = "1") int page,
			@RequestParam(value = "size", defaultValue = "15") int size) {
		try {
			Page<EventoAuditoria> resultado = service.paginar(tipo, id, inicio, fim, acao, ator, page, size);
			return ResponseEntity.ok(new PaginaRespostaDTO<>(respostas(resultado.getContent()), page, resultado.getSize(),
					resultado.getTotalElements(), Math.max(1, resultado.getTotalPages()), resultado.getTotalElements()));
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@GetMapping("/opcoes")
	@PreAuthorize("hasAuthority('" + Autorizacoes.AUDITORIA_VIEW + "')")
	public ResponseEntity<?> opcoes() {
		return ResponseEntity.ok(service.opcoes());
	}

	@GetMapping("/ator/{atorId}")
	@PreAuthorize("hasAuthority('" + Autorizacoes.AUDITORIA_VIEW + "')")
	public ResponseEntity<?> porAtor(@PathVariable Long atorId,
			@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime inicio,
			@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime fim) {
		return ResponseEntity.ok(respostas(service.porAtorEPeriodo(atorId, inicio, fim)));
	}

	/** Inclui o patrimônio dos eventos de Item (uma consulta só), para o frontend montar o link sem carregar o inventário. */
	private List<AuditEntryRespostaDTO> respostas(List<EventoAuditoria> eventos) {
		List<Long> itemIds = eventos.stream().filter(e -> "Item".equals(e.getTipoEntidade())).map(EventoAuditoria::getEntidadeId)
				.distinct().toList();
		Map<Long, String> patrimonios = itemIds.isEmpty() ? Map.of()
				: itemRepository.findAllById(itemIds).stream().collect(Collectors.toMap(Item::getId, Item::getPatrimonio));
		return eventos.stream().map(e -> AuditEntryRespostaDTO.de(e,
				"Item".equals(e.getTipoEntidade()) ? patrimonios.get(e.getEntidadeId()) : null)).toList();
	}
}

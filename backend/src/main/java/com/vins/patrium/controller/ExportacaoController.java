package com.vins.patrium.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.vins.patrium.dto.ExportacaoDTO;
import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.service.ExportacaoService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/exportacao")
@AllArgsConstructor
@PreAuthorize("hasAuthority('" + Autorizacoes.RELATORIO_VIEW + "')")
public class ExportacaoController {

	private static final MediaType XLSX = MediaType
			.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

	private ExportacaoService service;

	@PostMapping("/{formato}")
	public ResponseEntity<?> exportar(@PathVariable String formato, @RequestBody ExportacaoDTO dto,
			@RequestParam(value = "arquivo", required = false, defaultValue = "relatorio") String arquivo) {
		try {
			String nome = arquivo.replaceAll("[^A-Za-z0-9._-]", "-");
			return switch (formato.toLowerCase()) {
				case "xlsx" -> arquivo(service.excel(dto), XLSX, nome + ".xlsx");
				case "pdf" -> arquivo(service.pdf(dto), MediaType.APPLICATION_PDF, nome + ".pdf");
				default -> ResponseEntity.badRequest().body("Formato não suportado: " + formato + " (use xlsx ou pdf).");
			};
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	private static ResponseEntity<byte[]> arquivo(byte[] conteudo, MediaType tipo, String nome) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(tipo);
		headers.setContentDisposition(ContentDisposition.attachment().filename(nome).build());
		return ResponseEntity.ok().headers(headers).body(conteudo);
	}
}

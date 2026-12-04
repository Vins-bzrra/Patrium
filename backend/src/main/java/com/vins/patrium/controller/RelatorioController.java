package com.vins.patrium.controller;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.vins.patrium.security.Autorizacoes;
import com.vins.patrium.service.RelatorioExecutorService;
import com.vins.patrium.service.RelatorioService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/relatorios")
@AllArgsConstructor
@PreAuthorize("hasAuthority('" + Autorizacoes.RELATORIO_VIEW + "')")
public class RelatorioController {

	private RelatorioService service;
	private RelatorioExecutorService executor;

	/** Executa um relatório da tela Relatórios; filtros chegam como query params (unit, category, status, from, to...). */
	@GetMapping("/executar/{id}")
	public ResponseEntity<?> executar(@PathVariable String id, @RequestParam Map<String, String> filtros) {
		try {
			return ResponseEntity.ok(executor.executar(id, filtros));
		} catch (IllegalArgumentException | java.time.format.DateTimeParseException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@GetMapping("/inventario/por-status")
	public ResponseEntity<?> itensPorStatus() {
		return ResponseEntity.ok(service.itensPorStatus());
	}

	@GetMapping("/inventario/por-categoria")
	public ResponseEntity<?> itensPorCategoria() {
		return ResponseEntity.ok(service.itensPorCategoria());
	}

	@GetMapping("/inventario/por-unidade")
	public ResponseEntity<?> itensPorUnidade() {
		return ResponseEntity.ok(service.itensPorUnidadeResponsavel());
	}

	@GetMapping("/inventario/sem-numero-serie")
	public ResponseEntity<?> itensSemNumeroSerie() {
		return ResponseEntity.ok(service.itensSemNumeroSerie());
	}

	@GetMapping("/inventario/baixados")
	public ResponseEntity<?> itensBaixados() {
		return ResponseEntity.ok(service.itensBaixados());
	}

	@GetMapping("/patrimonial/valor-total")
	public ResponseEntity<?> valorTotal() {
		return ResponseEntity.ok(service.valorTotalDoInventario());
	}

	@GetMapping("/patrimonial/valor-por-categoria")
	public ResponseEntity<?> valorPorCategoria() {
		return ResponseEntity.ok(service.valorPorCategoria());
	}

	@GetMapping("/transferencias/por-status")
	public ResponseEntity<?> transferenciasPorStatus() {
		return ResponseEntity.ok(service.transferenciasPorStatus());
	}

	@GetMapping("/transferencias/por-periodo")
	public ResponseEntity<?> transferenciasPorPeriodo(
			@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime inicio,
			@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime fim) {
		return ResponseEntity.ok(service.transferenciasPorPeriodo(inicio, fim));
	}

	@GetMapping("/chamados/por-status")
	public ResponseEntity<?> chamadosPorStatus() {
		return ResponseEntity.ok(service.chamadosPorStatus());
	}

	@GetMapping("/chamados/por-prioridade")
	public ResponseEntity<?> chamadosPorPrioridade() {
		return ResponseEntity.ok(service.chamadosPorPrioridade());
	}

	@GetMapping("/chamados/por-categoria")
	public ResponseEntity<?> chamadosPorCategoria() {
		return ResponseEntity.ok(service.chamadosPorCategoria());
	}

	@GetMapping("/chamados/tempo-medio-atendimento")
	public ResponseEntity<?> tempoMedioAtendimento() {
		return ResponseEntity.ok(service.tempoMedioAtendimentoEmHoras());
	}
}

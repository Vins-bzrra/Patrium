package com.vins.patrium.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vins.patrium.entity.PrioridadeChamado;
import com.vins.patrium.entity.StatusChamado;
import com.vins.patrium.entity.StatusItem;
import com.vins.patrium.entity.StatusTransferencia;
import com.vins.patrium.repository.ChamadoRepository;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.repository.TransferenciaRepository;

import lombok.AllArgsConstructor;

/** Indicadores do Dashboard calculados com COUNT no banco (antes: listas completas no navegador). */
@RestController
@RequestMapping("/api/dashboard")
@AllArgsConstructor
public class DashboardController {

	private static final List<StatusChamado> ENCERRADOS = List.of(StatusChamado.RESOLVIDO, StatusChamado.FECHADO, StatusChamado.CANCELADO);

	private ItemRepository itemRepository;
	private TransferenciaRepository transferenciaRepository;
	private ChamadoRepository chamadoRepository;

	@GetMapping("/resumo")
	public ResponseEntity<?> resumo() {
		return ResponseEntity.ok(Map.of(
				"inventario", Map.of(
						"total", itemRepository.count(),
						"emUso", itemRepository.countByStatus(StatusItem.ATIVO),
						"disponivel", itemRepository.countByStatus(StatusItem.REGISTRADO),
						"manutencao", itemRepository.countByStatus(StatusItem.MANUTENCAO),
						"baixado", itemRepository.countByStatus(StatusItem.BAIXADO)),
				"transferencias", Map.of(
						"aprovacao", transferenciaRepository.countByStatus(StatusTransferencia.SOLICITADA),
						"envio", transferenciaRepository.countByStatus(StatusTransferencia.APROVADA),
						"recebimento", transferenciaRepository.countByStatus(StatusTransferencia.EM_TRANSITO)),
				"chamados", Map.of(
						"abertos", chamadoRepository.countByStatusNotIn(ENCERRADOS),
						"criticos", chamadoRepository.countByPrioridadeInAndStatusNotIn(
								List.of(PrioridadeChamado.ALTA, PrioridadeChamado.CRITICA), ENCERRADOS),
						"aguardando", chamadoRepository.countByStatus(StatusChamado.ABERTO))));
	}
}

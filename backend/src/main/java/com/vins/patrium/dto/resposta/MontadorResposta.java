package com.vins.patrium.dto.resposta;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.Transferencia;
import com.vins.patrium.repository.TransferenciaRepository;
import com.vins.patrium.service.TransferenciaDocumentoService;

import lombok.AllArgsConstructor;

/** Monta respostas de transferência/chamado com documento e vínculo resolvidos em lote. */
@Component
@AllArgsConstructor
public class MontadorResposta {

	private TransferenciaDocumentoService documentoService;
	private TransferenciaRepository transferenciaRepository;

	public TransferenciaRespostaDTO transferencia(Transferencia t) {
		return transferencias(List.of(t)).get(0);
	}

	public List<TransferenciaRespostaDTO> transferencias(List<Transferencia> lista) {
		Map<Long, List<DocumentoTransferenciaRespostaDTO>> termos = documentoService
				.metadados(lista.stream().map(Transferencia::getId).toList());
		return lista.stream()
				.map(t -> TransferenciaRespostaDTO.de(t, termos.getOrDefault(t.getId(), List.of()),
						t.getChamado() != null ? t.getChamado().getId() : null))
				.toList();
	}

	public ChamadoRespostaDTO chamado(Chamado c) {
		return chamados(List.of(c)).get(0);
	}

	public List<ChamadoRespostaDTO> chamados(List<Chamado> lista) {
		List<Long> chamadoIds = lista.stream().map(Chamado::getId).toList();
		List<Transferencia> transferencias = chamadoIds.isEmpty() ? List.of()
				: transferenciaRepository.findByChamadoIdInOrderByIdAsc(chamadoIds);
		Map<Long, List<DocumentoTransferenciaRespostaDTO>> termos = documentoService
				.metadados(transferencias.stream().map(Transferencia::getId).toList());

		Map<Long, List<TransferenciaVinculadaRespostaDTO>> porChamado = transferencias.stream()
				.collect(Collectors.groupingBy(t -> t.getChamado().getId(), Collectors.mapping(
						t -> new TransferenciaVinculadaRespostaDTO(t.getId(), t.getStatus().name(),
								TransferenciaRespostaDTO.documentoDeRecebimento(termos.getOrDefault(t.getId(), List.of()))),
						Collectors.toList())));

		return lista.stream().map(c -> ChamadoRespostaDTO.de(c, porChamado.getOrDefault(c.getId(), List.of()))).toList();
	}
}

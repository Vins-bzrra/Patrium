package com.vins.patrium.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.vins.patrium.dto.ContagemDTO;
import com.vins.patrium.dto.ValorPorChaveDTO;
import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.Item;
import com.vins.patrium.entity.StatusItem;
import com.vins.patrium.entity.Transferencia;
import com.vins.patrium.repository.ChamadoRepository;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.repository.TransferenciaRepository;

import lombok.AllArgsConstructor;

/**
 * Consultas de agregação para os relatórios de inventário, transferências e chamados.
 * Segue o mesmo padrão já usado em ItemService (carregar a lista filtrada e agrupar em
 * memória com Collectors.groupingBy) em vez de introduzir projeções JPQL, para manter
 * consistência com o restante do código — o volume de dados desta aplicação não justifica
 * agregação em banco.
 */
@Service
@AllArgsConstructor
public class RelatorioService {

	private ItemRepository itemRepository;
	private TransferenciaRepository transferenciaRepository;
	private ChamadoRepository chamadoRepository;

	// ---- Inventário ----

	public List<ContagemDTO> itensPorStatus() {
		return contar(itemRepository.findAll(), item -> item.getStatus().name());
	}

	public List<ContagemDTO> itensPorCategoria() {
		return contar(itemRepository.findByStatusNot(StatusItem.BAIXADO), item -> item.getCategoria().getNome());
	}

	public List<ContagemDTO> itensPorUnidadeResponsavel() {
		return contar(itemRepository.findByStatusNot(StatusItem.BAIXADO), item -> item.getUnidadeResponsavel().getNome());
	}

	public List<Item> itensSemNumeroSerie() {
		return itemRepository.findByNumeroSerieIsNullAndStatusNot(StatusItem.BAIXADO);
	}

	public List<Item> itensBaixados() {
		return itemRepository.findByStatus(StatusItem.BAIXADO);
	}

	// ---- Patrimonial ----

	public BigDecimal valorTotalDoInventario() {
		return itemRepository.findByStatusNot(StatusItem.BAIXADO).stream()
				.map(Item::getValorAquisicao)
				.filter(valor -> valor != null)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	public List<ValorPorChaveDTO> valorPorCategoria() {
		Map<String, BigDecimal> totais = itemRepository.findByStatusNot(StatusItem.BAIXADO).stream()
				.filter(item -> item.getValorAquisicao() != null)
				.collect(Collectors.groupingBy(item -> item.getCategoria().getNome(),
						Collectors.reducing(BigDecimal.ZERO, Item::getValorAquisicao, BigDecimal::add)));

		return totais.entrySet().stream()
				.map(entry -> new ValorPorChaveDTO(entry.getKey(), entry.getValue()))
				.sorted(Comparator.comparing(ValorPorChaveDTO::getChave))
				.collect(Collectors.toList());
	}

	// ---- Transferências ----

	public List<ContagemDTO> transferenciasPorStatus() {
		return contar(transferenciaRepository.findAll(), transferencia -> transferencia.getStatus().name());
	}

	public List<Transferencia> transferenciasPorPeriodo(LocalDateTime inicio, LocalDateTime fim) {
		return transferenciaRepository.findByDataSolicitacaoBetween(inicio, fim);
	}

	// ---- Chamados ----

	public List<ContagemDTO> chamadosPorStatus() {
		return contar(chamadoRepository.findAll(), chamado -> chamado.getStatus().name());
	}

	public List<ContagemDTO> chamadosPorPrioridade() {
		return contar(chamadoRepository.findAll(), chamado -> chamado.getPrioridade().name());
	}

	public List<ContagemDTO> chamadosPorCategoria() {
		return contar(chamadoRepository.findAll(), chamado -> chamado.getCategoria().name());
	}

	/**
	 * Tempo médio, em horas, entre abertura e fechamento dos chamados que já possuem data de
	 * fechamento registrada (RESOLVIDO, FECHADO ou CANCELADO).
	 */
	public Double tempoMedioAtendimentoEmHoras() {
		List<Chamado> encerrados = chamadoRepository.findAll().stream()
				.filter(chamado -> chamado.getDataFechamento() != null)
				.collect(Collectors.toList());

		if (encerrados.isEmpty()) {
			return 0.0;
		}

		return encerrados.stream()
				.mapToLong(chamado -> Duration.between(chamado.getDataAbertura(), chamado.getDataFechamento()).toMinutes())
				.average()
				.orElse(0.0) / 60.0;
	}

	private <T> List<ContagemDTO> contar(List<T> itens, java.util.function.Function<T, String> classificador) {
		Map<String, Long> contagem = itens.stream()
				.collect(Collectors.groupingBy(classificador, Collectors.counting()));

		return contagem.entrySet().stream()
				.map(entry -> new ContagemDTO(entry.getKey(), entry.getValue()))
				.sorted(Comparator.comparing(ContagemDTO::getChave))
				.collect(Collectors.toList());
	}
}

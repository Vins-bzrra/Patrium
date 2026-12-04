package com.vins.patrium.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vins.patrium.dto.resposta.ItemRespostaDTO;
import com.vins.patrium.dto.resposta.MontadorResposta;
import com.vins.patrium.entity.CategoriaItem;
import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.Item;
import com.vins.patrium.entity.Transferencia;
import com.vins.patrium.entity.UnidadeOrganizacional;
import com.vins.patrium.repository.CategoriaItemRepository;
import com.vins.patrium.repository.ChamadoRepository;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.repository.TransferenciaRepository;
import com.vins.patrium.repository.UnidadeOrganizacionalRepository;

import lombok.AllArgsConstructor;

/**
 * Itens, transferências e chamados relacionados a uma unidade (com subunidades), localização,
 * categoria (com subcategorias) ou item, filtrados no banco. Substitui o filtro que as telas de
 * detalhe faziam sobre as listas completas carregadas no navegador.
 */
@RestController
@RequestMapping("/api/relacionados")
@AllArgsConstructor
public class RelacionadosController {

	private ItemRepository itemRepository;
	private TransferenciaRepository transferenciaRepository;
	private ChamadoRepository chamadoRepository;
	private UnidadeOrganizacionalRepository unidadeRepository;
	private CategoriaItemRepository categoriaRepository;
	private MontadorResposta montador;

	@GetMapping
	@Transactional(readOnly = true)
	public ResponseEntity<?> relacionados(@RequestParam(required = false) Long unidadeId,
			@RequestParam(required = false) Long localizacaoId, @RequestParam(required = false) Long categoriaId,
			@RequestParam(required = false) Long itemId) {
		List<Item> itens;
		List<Transferencia> transferencias;
		List<Chamado> chamados;

		if (unidadeId != null) {
			List<Long> ids = descendentes(unidadeId, unidadeRepository.findAll(), UnidadeOrganizacional::getId,
					u -> u.getUnidadePai() != null ? u.getUnidadePai().getId() : null);
			itens = itemRepository.findByUnidadeResponsavelIdInOrderById(ids);
			transferencias = transferenciaRepository.envolvendoUnidades(ids);
			chamados = chamadoRepository.findByUnidadeIdInOrderByIdDesc(ids);
		} else if (localizacaoId != null) {
			itens = itemRepository.findByLocalizacaoIdOrderById(localizacaoId);
			transferencias = itens.isEmpty() ? List.of() : transferenciaRepository.envolvendoItens(itens.stream().map(Item::getId).toList());
			chamados = List.of();
		} else if (categoriaId != null) {
			List<Long> ids = descendentes(categoriaId, categoriaRepository.findAll(), CategoriaItem::getId,
					c -> c.getCategoriaPai() != null ? c.getCategoriaPai().getId() : null);
			itens = itemRepository.findByCategoriaIdInOrderById(ids);
			transferencias = List.of();
			chamados = List.of();
		} else if (itemId != null) {
			itens = List.of();
			transferencias = transferenciaRepository.envolvendoItens(List.of(itemId));
			chamados = chamadoRepository.findByItemIdOrderByIdDesc(itemId);
		} else {
			return ResponseEntity.badRequest().body("Informe unidadeId, localizacaoId, categoriaId ou itemId.");
		}

		Map<String, Object> resposta = new LinkedHashMap<>();
		resposta.put("itens", itens.stream().map(ItemRespostaDTO::de).toList());
		resposta.put("transferencias", montador.transferencias(transferencias));
		resposta.put("chamados", montador.chamados(chamados));
		return ResponseEntity.ok(resposta);
	}

	/**
	 * Contagens para a árvore de Organização: por unidade (somando subunidades) itens,
	 * transferências (como origem ou destino) e chamados; por categoria (somando subcategorias) itens.
	 */
	@GetMapping("/contagens")
	@Transactional(readOnly = true)
	public ResponseEntity<?> contagens() {
		List<UnidadeOrganizacional> unidades = unidadeRepository.findAll();
		List<CategoriaItem> categorias = categoriaRepository.findAll();
		Map<Long, List<Long>> descUnidade = new LinkedHashMap<>();
		for (UnidadeOrganizacional u : unidades) {
			descUnidade.put(u.getId(), descendentes(u.getId(), unidades, UnidadeOrganizacional::getId,
					x -> x.getUnidadePai() != null ? x.getUnidadePai().getId() : null));
		}
		Map<Long, List<Long>> descCategoria = new LinkedHashMap<>();
		for (CategoriaItem c : categorias) {
			descCategoria.put(c.getId(), descendentes(c.getId(), categorias, CategoriaItem::getId,
					x -> x.getCategoriaPai() != null ? x.getCategoriaPai().getId() : null));
		}

		Map<Long, Long> itensPorUnidadeDireta = new java.util.HashMap<>();
		Map<Long, Long> itensPorCategoriaDireta = new java.util.HashMap<>();
		for (Object[] linha : itemRepository.unidadeECategoriaDeCadaItem()) {
			if (linha[0] != null) itensPorUnidadeDireta.merge((Long) linha[0], 1L, Long::sum);
			if (linha[1] != null) itensPorCategoriaDireta.merge((Long) linha[1], 1L, Long::sum);
		}
		Map<Long, java.util.Set<Long>> transferenciasPorUnidadeDireta = new java.util.HashMap<>();
		for (Object[] linha : transferenciaRepository.unidadesEnvolvidas()) {
			Long transferencia = (Long) linha[0];
			for (int i = 1; i <= 2; i++) {
				if (linha[i] != null) {
					transferenciasPorUnidadeDireta.computeIfAbsent((Long) linha[i], k -> new java.util.HashSet<>()).add(transferencia);
				}
			}
		}
		Map<Long, Long> chamadosPorUnidadeDireta = new java.util.HashMap<>();
		for (Long unidade : chamadoRepository.unidadeDeCadaChamado()) {
			chamadosPorUnidadeDireta.merge(unidade, 1L, Long::sum);
		}

		Map<String, Map<String, Long>> porUnidade = new LinkedHashMap<>();
		descUnidade.forEach((id, ids) -> {
			java.util.Set<Long> transferencias = new java.util.HashSet<>();
			long itens = 0;
			long chamados = 0;
			for (Long u : ids) {
				itens += itensPorUnidadeDireta.getOrDefault(u, 0L);
				chamados += chamadosPorUnidadeDireta.getOrDefault(u, 0L);
				transferencias.addAll(transferenciasPorUnidadeDireta.getOrDefault(u, java.util.Set.of()));
			}
			porUnidade.put(String.valueOf(id), Map.of("itens", itens, "transferencias", (long) transferencias.size(), "chamados", chamados));
		});
		Map<String, Long> itensPorCategoria = new LinkedHashMap<>();
		descCategoria.forEach((id, ids) -> itensPorCategoria.put(String.valueOf(id),
				ids.stream().mapToLong(c -> itensPorCategoriaDireta.getOrDefault(c, 0L)).sum()));

		return ResponseEntity.ok(Map.of("unidades", porUnidade, "categorias", itensPorCategoria));
	}

	/** O próprio id e todos os descendentes na árvore (unidades ou categorias). */
	private static <T> List<Long> descendentes(Long raiz, List<T> todos, Function<T, Long> id, Function<T, Long> pai) {
		List<Long> resultado = new ArrayList<>(List.of(raiz));
		for (int i = 0; i < resultado.size(); i++) {
			Long atual = resultado.get(i);
			for (T t : todos) {
				if (atual.equals(pai.apply(t)) && !resultado.contains(id.apply(t))) {
					resultado.add(id.apply(t));
				}
			}
		}
		return resultado;
	}
}

package com.vins.patrium.service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.ItemTransferencia;
import com.vins.patrium.entity.PapelItemTransferencia;
import com.vins.patrium.entity.TipoTransferencia;
import com.vins.patrium.entity.Item;
import com.vins.patrium.entity.ItemChange;
import com.vins.patrium.entity.MotivoBaixa;
import com.vins.patrium.entity.StatusChamado;
import com.vins.patrium.entity.StatusItem;
import com.vins.patrium.entity.StatusTransferencia;
import com.vins.patrium.entity.Transferencia;
import com.vins.patrium.repository.ChamadoRepository;
import com.vins.patrium.repository.ItemChangeRepository;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.repository.TransferenciaRepository;
import com.vins.patrium.repository.UnidadeOrganizacionalRepository;

import lombok.AllArgsConstructor;

/**
 * Executa no servidor os relatórios da tela Relatórios (antes calculados no navegador a partir
 * das listas completas). Cada relatório devolve o mesmo formato que o frontend usava:
 * { preview: {kind: summary|breakdown|table, ...}, csvColumns, csvRows, opcoes: {filtro: [{label, value}]} }.
 * Os textos seguem a formatação da interface (datas dd/MM/yyyy, moeda pt-BR, "—" para vazio).
 */
@Service
@AllArgsConstructor
public class RelatorioExecutorService {

	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final Map<MotivoBaixa, String> MOTIVO_BAIXA = Map.of(
			MotivoBaixa.DESCARTADO, "Descartado", MotivoBaixa.VENDIDO, "Vendido", MotivoBaixa.DOADO, "Doado",
			MotivoBaixa.PERDIDO, "Perdido", MotivoBaixa.FURTADO, "Furtado", MotivoBaixa.DANIFICADO, "Danificado",
			MotivoBaixa.OBSOLETO, "Obsoleto", MotivoBaixa.DEVOLVIDO, "Devolvido", MotivoBaixa.OUTRO, "Outro");

	private ItemRepository itemRepository;
	private TransferenciaRepository transferenciaRepository;
	private ChamadoRepository chamadoRepository;
	private ItemChangeRepository itemChangeRepository;
	private UnidadeOrganizacionalRepository unidadeRepository;

	/** Linhas enviadas na pré-visualização; o conjunto completo só vai na exportação (completo=true). */
	private static final int LIMITE_PREVIEW = 200;

	@Transactional(readOnly = true)
	public Map<String, Object> executar(String id, Map<String, String> filtros) {
		Map<String, String> f = new LinkedHashMap<>();
		filtros.forEach((k, v) -> f.put(k, v == null ? "" : v.trim()));
		boolean completo = "true".equals(f.remove("completo"));
		Map<String, Object> r = gerar(id, f);
		return completo ? r : paraPreview(r);
	}

	/**
	 * Com dezenas de milhares de itens, serializar todas as linhas (duas vezes: detalhe + CSV) e
	 * renderizá-las no navegador dominava o tempo da tela. A pré-visualização leva só as primeiras
	 * linhas e o total; a exportação pede o relatório completo.
	 */
	@SuppressWarnings("unchecked")
	private static Map<String, Object> paraPreview(Map<String, Object> r) {
		Map<String, Object> preview = (Map<String, Object>) r.get("preview");
		if ("table".equals(preview.get("kind"))) {
			List<List<Object>> linhas = (List<List<Object>>) preview.get("rows");
			Map<String, Object> novo = new LinkedHashMap<>(preview);
			novo.put("rows", linhas.subList(0, Math.min(LIMITE_PREVIEW, linhas.size())));
			novo.put("totalRows", linhas.size());
			r.put("preview", novo);
		}
		Map<String, Object> detalhe = (Map<String, Object>) r.get("details");
		if (detalhe != null) {
			List<List<Object>> linhas = (List<List<Object>>) detalhe.get("rows");
			r.put("details", Map.of("columns", detalhe.get("columns"), "rows", linhas.subList(0, Math.min(LIMITE_PREVIEW, linhas.size())),
					"total", linhas.size()));
		}
		r.put("csvRows", List.of());
		return r;
	}

	private Map<String, Object> gerar(String id, Map<String, String> f) {
		return switch (id) {
			case "inv-status" -> invStatus(f);
			case "inv-category" -> invCategory(f);
			case "inv-unit" -> invUnit(f);
			case "inv-location" -> invLocation(f);
			case "inv-no-serial" -> invNoSerial(f);
			case "inv-written-off" -> invWrittenOff(f);
			case "pat-total-value" -> patTotalValue(f);
			case "pat-value-category" -> patValueCategory(f);
			case "trf-status" -> trfStatus(f);
			case "trf-period" -> trfPeriod(f);
			case "trf-substitution" -> trfSubstituicao(f);
			case "tkt-status" -> tktStatus(f);
			case "tkt-priority" -> tktPriority(f);
			case "tkt-category" -> tktCategory(f);
			case "tkt-mttr" -> tktMttr(f);
			case "leg-movement" -> legMovement(f);
			case "leg-changes" -> legChanges(f);
			case "leg-quantity" -> legQuantity(f);
			default -> throw new IllegalArgumentException("Relatório desconhecido: " + id);
		};
	}

	// ---------- Inventário ----------

	private Map<String, Object> invStatus(Map<String, String> f) {
		List<Item> itens = itens(i -> eq(f, "unit", unidade(i)) && eq(f, "category", categoria(i)));
		return comDetalhe(breakdown(contar(itens, i -> i.getStatus().name()), "Status", opcoes("unit", unidades(), "category", categoriasDeItens())),
				COLUNAS_ITEM, linhasDeItens(itens));
	}

	private Map<String, Object> invCategory(Map<String, String> f) {
		List<Item> itens = itens(i -> eq(f, "unit", unidade(i)));
		return comDetalhe(breakdown(contar(itens, this::categoria), "Categoria", opcoes("unit", unidades())), COLUNAS_ITEM, linhasDeItens(itens));
	}

	private Map<String, Object> invUnit(Map<String, String> f) {
		List<Item> itens = itens(i -> eq(f, "category", categoria(i)) && eq(f, "status", i.getStatus().name()));
		return comDetalhe(breakdown(contar(itens, this::unidade), "Unidade", opcoes("category", categoriasDeItens(), "status", statusDeItens())),
				COLUNAS_ITEM, linhasDeItens(itens));
	}

	/** Itens em cada localização, ordenados por localização e patrimônio. */
	private Map<String, Object> invLocation(Map<String, String> f) {
		List<Item> itens = itens(i -> i.getStatus() != StatusItem.BAIXADO && eq(f, "location", localizacao(i)) && eq(f, "unit", unidade(i))
				&& eq(f, "category", categoria(i)) && eq(f, "status", i.getStatus().name())).stream()
				.sorted(Comparator.comparing(this::localizacao).thenComparing(Item::getPatrimonio)).toList();
		List<List<Object>> linhas = itens.stream().map(i -> linha(localizacao(i), unidade(i), i.getPatrimonio(), nome(i),
				texto(i.getNumeroSerie()), categoria(i), i.getStatus().name(), i.getCondicao() != null ? i.getCondicao().name() : "—",
				texto(i.getResponsavelAtual()), i.getDataAquisicao() != null ? i.getDataAquisicao().format(DATA) : "—",
				moeda(i.getValorAquisicao()))).toList();
		long locais = itens.stream().map(this::localizacao).distinct().count();
		return tabela(List.of("Localização", "Unidade", "Patrimônio", "Item", "Nº de série", "Categoria", "Status", "Condição",
				"Responsável", "Aquisição", "Valor"), linhas,
				opcoes("location", localizacoesDeItens(), "unit", unidades(),
						"category", categoriasDeItens(), "status", statusDeItens()),
				itens.size() + " item(ns) em " + locais + " localização(ões) · " + moeda(somar(itens)));
	}

	private Map<String, Object> invNoSerial(Map<String, String> f) {
		List<Item> itens = itens(i -> (i.getNumeroSerie() == null || i.getNumeroSerie().isBlank())
				&& eq(f, "unit", unidade(i)) && eq(f, "category", categoria(i)));
		return tabela(COLUNAS_ITEM, linhasDeItens(itens), opcoes("unit", unidades(), "category", categoriasDeItens()),
				itens.size() + " item(ns) sem número de série");
	}

	private Map<String, Object> invWrittenOff(Map<String, String> f) {
		List<Item> itens = itens(i -> i.getStatus() == StatusItem.BAIXADO && eq(f, "unit", unidade(i)) && eq(f, "category", categoria(i)));
		List<List<Object>> linhas = itens.stream().map(i -> linha(i.getPatrimonio(), nome(i), texto(i.getNumeroSerie()), categoria(i),
				unidade(i), i.getMotivoBaixa() != null ? MOTIVO_BAIXA.get(i.getMotivoBaixa()) : "—",
				i.getDataBaixa() != null ? i.getDataBaixa().format(DATA_HORA) : "—", texto(i.getUsuarioBaixa()),
				texto(i.getObservacaoBaixa()), moeda(i.getValorAquisicao()))).toList();
		return tabela(List.of("Patrimônio", "Item", "Nº de série", "Categoria", "Unidade", "Motivo", "Data da baixa", "Baixado por",
				"Observação", "Valor"), linhas, opcoes("unit", unidades(), "category", categoriasDeItens()),
				itens.size() + " item(ns) baixado(s) · " + moeda(somar(itens)) + " em valor de aquisição");
	}

	// ---------- Patrimonial ----------

	private Map<String, Object> patTotalValue(Map<String, String> f) {
		List<Item> itens = itens(i -> i.getStatus() != StatusItem.BAIXADO && eq(f, "unit", unidade(i)) && eq(f, "category", categoria(i)));
		BigDecimal total = itens.stream().map(i -> i.getValorAquisicao() != null ? i.getValorAquisicao() : BigDecimal.ZERO)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		long comValor = itens.stream().filter(i -> i.getValorAquisicao() != null).count();
		Map<String, Object> preview = new LinkedHashMap<>();
		preview.put("kind", "summary");
		preview.put("value", moeda(total));
		preview.put("label", "Valor total do patrimônio");
		preview.put("sublabel", itens.size() + " itens considerados · média de "
				+ moeda(comValor == 0 ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(comValor), 2, java.math.RoundingMode.HALF_UP))
				+ (comValor < itens.size() ? " · " + (itens.size() - comValor) + " sem valor informado" : ""));
		return comDetalhe(resultado(preview, List.of(), List.of(), opcoes("unit", unidades(), "category", categoriasDeItens())),
				COLUNAS_ITEM, linhasDeItens(itens));
	}

	private Map<String, Object> patValueCategory(Map<String, String> f) {
		List<Item> itens = itens(i -> i.getStatus() != StatusItem.BAIXADO && eq(f, "unit", unidade(i)));
		Map<String, long[]> contagem = new LinkedHashMap<>();
		Map<String, BigDecimal> totais = new LinkedHashMap<>();
		for (Item i : itens) {
			contagem.computeIfAbsent(categoria(i), k -> new long[1])[0]++;
			totais.merge(categoria(i), i.getValorAquisicao() != null ? i.getValorAquisicao() : BigDecimal.ZERO, BigDecimal::add);
		}
		List<Map<String, Object>> itensPreview = contagem.entrySet().stream()
				.sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]))
				.map(e -> {
					Map<String, Object> m = new LinkedHashMap<>();
					m.put("label", e.getKey());
					m.put("count", e.getValue()[0]);
					m.put("extra", moeda(totais.get(e.getKey())));
					return m;
				}).toList();
		List<List<Object>> linhas = itensPreview.stream().map(m -> linha(m.get("label"), m.get("count"), m.get("extra"))).toList();
		return comDetalhe(resultado(Map.of("kind", "breakdown", "items", itensPreview), List.of("Categoria", "Quantidade", "Valor total"), linhas,
				opcoes("unit", unidades())), COLUNAS_ITEM, linhasDeItens(itens));
	}

	// ---------- Transferências ----------

	private Map<String, Object> trfStatus(Map<String, String> f) {
		List<Transferencia> lista = transferencias(t -> eq(f, "unit", destino(t)) && eq(f, "type", tipo(t)) && noPeriodo(t.getDataSolicitacao(), f));
		return comDetalhe(breakdown(contar(lista, t -> t.getStatus().name()), "Status", opcoes("unit", unidades(), "type", tipos())),
				COLUNAS_TRANSFERENCIA, lista.stream().map(this::linhaTransferencia).toList());
	}

	private Map<String, Object> trfPeriod(Map<String, String> f) {
		List<Transferencia> lista = transferencias(t -> eq(f, "status", t.getStatus().name()) && eq(f, "type", tipo(t))
				&& noPeriodo(t.getDataSolicitacao(), f));
		return tabela(COLUNAS_TRANSFERENCIA, lista.stream().map(this::linhaTransferencia).toList(),
				opcoes("status", nomes(transferenciaRepository.statusDistintos()), "type", tipos()),
				lista.size() + " transferência(s) · " + lista.stream().mapToInt(t -> t.getItens().size()).sum() + " item(ns) movimentado(s)");
	}

	/** Uma linha por item substituído: quem saiu, para onde foi, quem entrou e o chamado de origem. */
	private Map<String, Object> trfSubstituicao(Map<String, String> f) {
		List<Transferencia> lista = transferencias(t -> t.getTipo() == TipoTransferencia.SUBSTITUICAO && eq(f, "unit", destino(t))
				&& noPeriodo(t.getDataSolicitacao(), f));
		List<List<Object>> linhas = new ArrayList<>();
		for (Transferencia t : lista) {
			for (ItemTransferencia entra : t.getItens()) {
				if (entra.getPapel() != PapelItemTransferencia.ENTREGUE || entra.getSubstitui() == null) {
					continue;
				}
				ItemTransferencia sai = entra.getSubstitui();
				linhas.add(linha(String.valueOf(t.getId()), t.getDataSolicitacao().format(DATA), sai.getItem().getPatrimonio(),
						texto(sai.getItem().getMarca() + " " + sai.getItem().getModelo()),
						sai.getUnidadeDestino() != null ? sai.getUnidadeDestino().getNome() : "—",
						entra.getItem().getPatrimonio(), texto(entra.getItem().getMarca() + " " + entra.getItem().getModelo()),
						destino(t), t.getStatus().name(), t.getChamado() != null ? String.valueOf(t.getChamado().getId()) : "—"));
			}
		}
		List<String> colunas = List.of("Transferência", "Solicitada em", "Item substituído", "Modelo", "Destino do substituído",
				"Item substituto", "Modelo do substituto", "Setor", "Status", "Chamado");
		return tabela(colunas, linhas, opcoes("unit", unidades()), linhas.size() + " substituição(ões)");
	}

	// ---------- Chamados ----------

	private Map<String, Object> tktStatus(Map<String, String> f) {
		List<Chamado> lista = chamados(c -> eq(f, "category", c.getCategoria().name()) && eq(f, "responsible", responsavel(c)));
		return comDetalhe(breakdown(contar(lista, c -> c.getStatus().name()), "Status",
				opcoes("category", categoriasDeChamados(), "responsible", ordenados(chamadoRepository.responsaveisDistintos()))),
				COLUNAS_CHAMADO, lista.stream().map(this::linhaChamado).toList());
	}

	private Map<String, Object> tktPriority(Map<String, String> f) {
		List<Chamado> lista = chamados(c -> eq(f, "category", c.getCategoria().name()));
		return comDetalhe(breakdown(contar(lista, c -> c.getPrioridade().name()), "Prioridade",
				opcoes("category", categoriasDeChamados())),
				COLUNAS_CHAMADO, lista.stream().map(this::linhaChamado).toList());
	}

	private Map<String, Object> tktCategory(Map<String, String> f) {
		List<Chamado> lista = chamados(c -> eq(f, "status", c.getStatus().name()));
		return comDetalhe(breakdown(contar(lista, c -> c.getCategoria().name()), "Categoria",
				opcoes("status", nomes(chamadoRepository.statusDistintos()))),
				COLUNAS_CHAMADO, lista.stream().map(this::linhaChamado).toList());
	}

	private Map<String, Object> tktMttr(Map<String, String> f) {
		Set<StatusChamado> resolvidos = Set.of(StatusChamado.RESOLVIDO, StatusChamado.FECHADO);
		List<Chamado> lista = chamados(c -> eq(f, "category", c.getCategoria().name()) && resolvidos.contains(c.getStatus()));
		List<List<Object>> linhas = new ArrayList<>();
		double totalHoras = 0;
		for (Chamado c : lista) {
			LocalDateTime abertura = c.getDataAbertura();
			LocalDateTime resolucao = atualizadoEm(c);
			double horas = Math.max(0, Duration.between(abertura, resolucao).toMinutes() / 60.0);
			totalHoras += horas;
			linhas.add(linha(String.valueOf(c.getId()), c.getTitulo(), c.getCategoria().name(), c.getPrioridade().name(),
					texto(responsavel(c)), abertura.format(DATA_HORA), resolucao.format(DATA_HORA), String.format(Locale.US, "%.1f", horas)));
		}
		double media = linhas.isEmpty() ? 0 : totalHoras / linhas.size();
		Map<String, Object> preview = new LinkedHashMap<>();
		preview.put("kind", "summary");
		preview.put("value", String.format(Locale.US, "%.1f h", media));
		preview.put("label", "Tempo médio de atendimento");
		preview.put("sublabel", "baseado em " + linhas.size() + " chamado(s) resolvido(s)");
		return resultado(preview, List.of("Chamado", "Título", "Categoria", "Prioridade", "Responsável", "Aberto em", "Resolvido em", "Horas"), linhas,
				opcoes("category", categoriasDeChamados()));
	}

	// ---------- Legados ----------

	private Map<String, Object> legMovement(Map<String, String> f) {
		List<Transferencia> lista = transferencias(t -> t.getStatus() == StatusTransferencia.RECEBIDA && eq(f, "unit", destino(t))
				&& noPeriodo(t.getDataRecebimento(), f));
		List<List<Object>> linhas = lista.stream().map(t -> linha(String.valueOf(t.getId()),
				t.getItens().stream().map(it -> Objects.toString(it.getItem().getDescricao(), "")).collect(Collectors.joining(", ")),
				origens(t), destino(t), t.getDataRecebimento() != null ? t.getDataRecebimento().format(DATA_HORA) : "—")).toList();
		return tabela(List.of("Código", "Itens", "Origem(ns)", "Destino", "Concluída em"), linhas, opcoes("unit", unidades()));
	}

	/** Uma única consulta no lugar das N requisições (uma por item) que o navegador fazia. */
	private Map<String, Object> legChanges(Map<String, String> f) {
		List<ItemChange> todas = itemChangeRepository.findAll();
		List<ItemChange> alteracoes = todas.stream()
				.filter(c -> eq(f, "field", c.getAttributeName()) && noPeriodo(c.getChangeDateTime(), f))
				.sorted(Comparator.comparing(ItemChange::getChangeDateTime).reversed())
				.toList();
		Map<String, String> rotuloPorPatrimonio = new LinkedHashMap<>();
		for (Object[] r : itemRepository.rotulosDeItens()) {
			String descricao = r[1] != null && !((String) r[1]).isBlank() ? (String) r[1] : r[2] + " " + r[3];
			rotuloPorPatrimonio.putIfAbsent((String) r[0], descricao + " (" + r[0] + ")");
		}
		List<List<Object>> linhas = alteracoes.stream().map(c -> linha(
				rotuloPorPatrimonio.getOrDefault(c.getPatrimonyItem(), c.getPatrimonyItem()), c.getAttributeName(),
				c.getOldValue(), c.getNewValue(), c.getUserName(), c.getChangeDateTime().format(DATA_HORA))).toList();
		return tabela(List.of("Item", "Campo", "De", "Para", "Por", "Quando"), linhas,
				opcoes("field", distintos(todas, ItemChange::getAttributeName, true)));
	}

	private Map<String, Object> legQuantity(Map<String, String> f) {
		List<Item> itens = itens(i -> eq(f, "category", categoria(i)) && eq(f, "unit", unidade(i)));
		Map<String, Long> contagem = itens.stream()
				.collect(Collectors.groupingBy(i -> categoria(i) + "|" + unidade(i), LinkedHashMap::new, Collectors.counting()));
		List<List<Object>> linhas = contagem.entrySet().stream()
				.sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
				.map(e -> {
					String[] partes = e.getKey().split("\\|", 2);
					return linha(partes[0], partes[1], e.getValue());
				}).toList();
		return tabela(List.of("Categoria", "Unidade", "Quantidade"), linhas, opcoes("category", categoriasDeItens(), "unit", unidades()));
	}

	// ---------- Linhas detalhadas ----------

	private static final List<String> COLUNAS_ITEM = List.of("Patrimônio", "Item", "Nº de série", "Categoria", "Status", "Condição",
			"Unidade", "Localização", "Responsável", "Valor");
	private static final List<String> COLUNAS_CHAMADO = List.of("Chamado", "Título", "Categoria", "Prioridade", "Status", "Unidade",
			"Item", "Solicitante", "Responsável", "Aberto em", "Encerrado em");
	private static final List<String> COLUNAS_TRANSFERENCIA = List.of("Código", "Solicitada em", "Itens", "Origem(ns)", "Destino",
			"Local de destino", "Solicitante", "Status", "Recebida em");

	private List<List<Object>> linhasDeItens(List<Item> itens) {
		return itens.stream().sorted(Comparator.comparing(Item::getPatrimonio)).map(i -> linha(i.getPatrimonio(), nome(i),
				texto(i.getNumeroSerie()), categoria(i), i.getStatus().name(), i.getCondicao() != null ? i.getCondicao().name() : "—",
				unidade(i), localizacao(i), texto(i.getResponsavelAtual()), moeda(i.getValorAquisicao()))).toList();
	}

	private List<Object> linhaChamado(Chamado c) {
		return linha(String.valueOf(c.getId()), c.getTitulo(), c.getCategoria().name(), c.getPrioridade().name(), c.getStatus().name(),
				c.getUnidade() != null ? c.getUnidade().getNome() : "—", c.getItem() != null ? c.getItem().getPatrimonio() : "—",
				texto(nomeDe(c.getSolicitante())), texto(responsavel(c)), c.getDataAbertura().format(DATA_HORA),
				c.getDataFechamento() != null ? c.getDataFechamento().format(DATA_HORA) : "—");
	}

	private List<Object> linhaTransferencia(Transferencia t) {
		return linha(String.valueOf(t.getId()), t.getDataSolicitacao().format(DATA),
				t.getItens().stream().map(it -> it.getItem().getPatrimonio()).collect(Collectors.joining(", ")), origens(t), destino(t),
				t.getLocalizacaoDestino() != null ? t.getLocalizacaoDestino().getNome() : "—", texto(nomeDe(t.getSolicitante())),
				t.getStatus().name(), t.getDataRecebimento() != null ? t.getDataRecebimento().format(DATA_HORA) : "—");
	}

	private static String nomeDe(com.vins.patrium.entity.Users u) {
		return u != null ? (u.getName() + " " + Objects.toString(u.getLastName(), "")).trim() : null;
	}

	private static String texto(String v) {
		return v != null && !v.isBlank() ? v : "—";
	}

	private static String nome(Item i) {
		return i.getMarca() + " " + i.getModelo();
	}

	private String localizacao(Item i) {
		return i.getLocalizacao() != null ? i.getLocalizacao().getNome() : "Sem localização";
	}

	private static BigDecimal somar(List<Item> itens) {
		return itens.stream().map(i -> i.getValorAquisicao() != null ? i.getValorAquisicao() : BigDecimal.ZERO).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	// ---------- Dados ----------

	private List<Item> itens(Predicate<Item> filtro) {
		return itemRepository.findAllParaRelatorio().stream().filter(filtro).toList();
	}

	private List<Transferencia> transferencias(Predicate<Transferencia> filtro) {
		return transferenciaRepository.findAllParaRelatorio().stream().filter(filtro).toList();
	}

	private List<Chamado> chamados(Predicate<Chamado> filtro) {
		return chamadoRepository.findAllParaRelatorio().stream().filter(filtro).toList();
	}

	private String unidade(Item i) {
		return i.getUnidadeResponsavel() != null ? i.getUnidadeResponsavel().getNome() : "—";
	}

	private String categoria(Item i) {
		return i.getCategoria() != null ? i.getCategoria().getNome() : "—";
	}

	private static String tipo(Transferencia t) {
		return t.getTipo() != null ? t.getTipo().name() : "";
	}

	private static List<String> tipos() {
		return Arrays.stream(TipoTransferencia.values()).map(Enum::name).toList();
	}

	private static String destino(Transferencia t) {
		return t.getUnidadeDestino() != null ? t.getUnidadeDestino().getNome() : "—";
	}

	private static String origens(Transferencia t) {
		return t.getItens().stream().map(it -> it.getUnidadeOrigem() != null ? it.getUnidadeOrigem().getNome() : "—")
				.collect(Collectors.toCollection(LinkedHashSet::new)).stream().collect(Collectors.joining(", "));
	}

	private String responsavel(Chamado c) {
		return nomeDe(c.getResponsavel());
	}

	/** Mesmo critério de "última atualização" usado na resposta do chamado. */
	private static LocalDateTime atualizadoEm(Chamado c) {
		return c.getDataFechamento() != null ? c.getDataFechamento() : c.getDataAbertura();
	}

	// ---------- Filtros e opções ----------

	private static boolean eq(Map<String, String> f, String chave, String valor) {
		String filtro = f.getOrDefault(chave, "");
		return filtro.isEmpty() || filtro.equals(valor);
	}

	/** Período por data (inclusive), como a interface: compara só o dia. */
	private static boolean noPeriodo(LocalDateTime quando, Map<String, String> f) {
		String de = f.getOrDefault("from", "");
		String ate = f.getOrDefault("to", "");
		if (de.isEmpty() && ate.isEmpty()) {
			return true;
		}
		if (quando == null) {
			return false;
		}
		LocalDate dia = quando.toLocalDate();
		if (!de.isEmpty() && dia.isBefore(LocalDate.parse(de))) {
			return false;
		}
		return ate.isEmpty() || !dia.isAfter(LocalDate.parse(ate));
	}

	// As opções de filtro vêm de consultas de valores distintos: antes cada relatório recarregava a
	// lista completa (com joins) mais 2-3 vezes só para montá-las.

	private List<String> unidades() {
		return unidadeRepository.nomes();
	}

	private List<String> categoriasDeItens() {
		return itemRepository.categoriasDistintas();
	}

	private List<String> statusDeItens() {
		return nomes(itemRepository.statusDistintos());
	}

	private List<String> localizacoesDeItens() {
		List<String> locais = new ArrayList<>(itemRepository.localizacoesDistintas());
		if (itemRepository.countByLocalizacaoIsNull() > 0) {
			locais.add("Sem localização");
		}
		return ordenados(locais);
	}

	private List<String> categoriasDeChamados() {
		return nomes(chamadoRepository.categoriasDistintas());
	}

	private static List<String> nomes(List<? extends Enum<?>> valores) {
		return ordenados(valores.stream().map(Enum::name).toList());
	}

	private static List<String> ordenados(List<String> valores) {
		return new ArrayList<>(new TreeSet<>(valores));
	}

	private static <T> List<String> distintos(List<T> lista, Function<T, String> chave, boolean ordenar) {
		Set<String> valores = ordenar ? new TreeSet<>() : new LinkedHashSet<>();
		for (T t : lista) {
			String v = chave.apply(t);
			if (v != null) {
				valores.add(v);
			}
		}
		return new ArrayList<>(valores);
	}

	private static Map<String, List<Map<String, String>>> opcoes(Object... chaveValores) {
		Map<String, List<Map<String, String>>> mapa = new LinkedHashMap<>();
		for (int i = 0; i < chaveValores.length; i += 2) {
			@SuppressWarnings("unchecked")
			List<String> valores = (List<String>) chaveValores[i + 1];
			mapa.put((String) chaveValores[i], valores.stream().map(v -> Map.of("label", v, "value", v)).toList());
		}
		return mapa;
	}

	// ---------- Montagem do resultado ----------

	private static <T> List<Map<String, Object>> contar(List<T> lista, Function<T, String> chave) {
		Map<String, Long> contagem = lista.stream().collect(Collectors.groupingBy(chave, LinkedHashMap::new, Collectors.counting()));
		int total = lista.size();
		return contagem.entrySet().stream()
				.sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
				.map(e -> {
					Map<String, Object> m = new LinkedHashMap<>();
					m.put("label", e.getKey());
					m.put("count", e.getValue());
					m.put("extra", String.format(Locale.forLanguageTag("pt-BR"), "%.1f%%", 100.0 * e.getValue() / total));
					return m;
				}).toList();
	}

	private static Map<String, Object> breakdown(List<Map<String, Object>> itens, String rotulo,
			Map<String, List<Map<String, String>>> opcoes) {
		List<List<Object>> linhas = itens.stream().map(m -> linha(m.get("label"), m.get("count"), m.get("extra"))).toList();
		long total = itens.stream().mapToLong(m -> (Long) m.get("count")).sum();
		return resultado(Map.of("kind", "breakdown", "items", itens, "total", total), List.of(rotulo, "Quantidade", "%"), linhas, opcoes);
	}

	private static Map<String, Object> tabela(List<String> colunas, List<List<Object>> linhas,
			Map<String, List<Map<String, String>>> opcoes) {
		return tabela(colunas, linhas, opcoes, linhas.size() + " registro(s)");
	}

	private static Map<String, Object> tabela(List<String> colunas, List<List<Object>> linhas,
			Map<String, List<Map<String, String>>> opcoes, String resumo) {
		return resultado(Map.of("kind", "table", "columns", colunas, "rows", linhas, "summary", resumo), colunas, linhas, opcoes);
	}

	/** Anexa os registros que compõem um resumo/agrupamento; a exportação passa a sair com esse detalhe. */
	private static Map<String, Object> comDetalhe(Map<String, Object> r, List<String> colunas, List<List<Object>> linhas) {
		r.put("details", Map.of("columns", colunas, "rows", linhas));
		r.put("csvColumns", colunas);
		r.put("csvRows", linhas);
		return r;
	}

	private static Map<String, Object> resultado(Map<String, Object> preview, List<String> colunas, List<List<Object>> linhas,
			Map<String, List<Map<String, String>>> opcoes) {
		Map<String, Object> r = new LinkedHashMap<>();
		r.put("preview", preview);
		r.put("csvColumns", colunas);
		r.put("csvRows", linhas);
		r.put("opcoes", opcoes);
		return r;
	}

	private static List<Object> linha(Object... valores) {
		List<Object> l = new ArrayList<>(valores.length);
		for (Object v : valores) {
			l.add(v);
		}
		return l;
	}

	private static String moeda(BigDecimal valor) {
		if (valor == null) {
			return "—";
		}
		return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(valor);
	}
}

package com.vins.patrium.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import com.vins.patrium.entity.*;
import com.vins.patrium.repository.*;
import com.vins.patrium.dto.*;
import com.vins.patrium.infraestrutura.pdf.GeradorPdf;
import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
@AllArgsConstructor
public class ItemService {

	private ItemRepository repository;
	private ItemChangeRepository changeRepository;
	private ItemMovementHistoryRepository historyRepository;
	private UnidadeOrganizacionalRepository unidadeRepository;
	private LocalizacaoRepository localizacaoRepository;
	private CategoriaItemRepository categoriaRepository;
	private TemplateEngine templateEngine;
	private GeradorPdf geradorPdf;
	private AuditoriaService auditoriaService;
	private ParametroService parametroService;

	public void createItem(ItemDTO itemDto, Users ator) {
		try {
			if (isPatrimonyInUse(itemDto.getPatrimonio())) {
				throw new RuntimeException("O número de patrimônio já está em uso por outro item.");
			}

			if (itemDto.getNumeroSerie() != null && !itemDto.getNumeroSerie().isBlank()
					&& isSerialUnique(itemDto.getNumeroSerie())) {
				throw new RuntimeException("O Serial informado já está registrado em outro item.");
			}

			CategoriaItem categoria = buscarCategoriaOuFalhar(itemDto.getCategoriaId());
			UnidadeOrganizacional unidadeResponsavel = buscarUnidadeOuFalhar(itemDto.getUnidadeResponsavelId());
			Localizacao localizacao = buscarLocalizacaoSeInformada(itemDto.getLocalizacaoId());

			Item item = new Item();
			item.setMarca(itemDto.getMarca());
			item.setModelo(itemDto.getModelo());
			item.setDataAquisicao(itemDto.getDataAquisicao());
			item.setFornecedor(itemDto.getFornecedor());
			item.setValorAquisicao(itemDto.getValorAquisicao());
			item.setUnidadeResponsavel(unidadeResponsavel);
			item.setLocalizacao(localizacao);
			item.setDescricao(itemDto.getDescricao());
			item.setPatrimonio(itemDto.getPatrimonio());
			item.setNumeroSerie(itemDto.getNumeroSerie());
			item.setCategoria(categoria);
			item.setStatus(statusInicial(itemDto.getStatus()));
			item.setCondicao(itemDto.getCondicao() != null ? CondicaoItem.valueOf(itemDto.getCondicao()) : CondicaoItem.NOVO);

			repository.save(item);

			auditoriaService.registrar("Item", item.getId(), AcaoAuditoria.CRIACAO, ator, null, item.getPatrimonio(),
					"Item cadastrado: " + item.getPatrimonio());
		} catch (RuntimeException e) {
			throw e;
		} catch (Exception e) {
			throw new RuntimeException("Falha ao registrar o item", e);
		}
	}

	/** Cadastro em lote numa única transação: se uma linha falhar, nenhuma é gravada. */
	@Transactional
	public int createItems(List<ItemDTO> itens, Users ator) {
		if (itens == null || itens.isEmpty()) {
			throw new RuntimeException("Nenhum item informado.");
		}
		if (itens.size() > 500) {
			throw new RuntimeException("Envie no máximo 500 itens por lote.");
		}
		for (int i = 0; i < itens.size(); i++) {
			try {
				createItem(itens.get(i), ator);
			} catch (RuntimeException e) {
				throw new RuntimeException("Linha " + (i + 1) + " (patrimônio " + itens.get(i).getPatrimonio() + "): " + e.getMessage(), e);
			}
		}
		return itens.size();
	}

	/**
	 * Baixa lógica: nunca remove o registro do item, apenas encerra seu ciclo de vida
	 * preservando o histórico para auditoria/relatórios.
	 */
	@Transactional
	public void baixarItem(Long id, String motivo, String observacao, Users user) {
		Optional<Item> optionalItem = repository.findById(id);
		if (optionalItem.isEmpty()) {
			throw new RuntimeException("Item não encontrado");
		}

		Item item = optionalItem.get();

		if (item.getStatus() == StatusItem.BAIXADO) {
			throw new RuntimeException("Item já está baixado");
		}

		MotivoBaixa motivoBaixa;
		try {
			motivoBaixa = MotivoBaixa.valueOf(motivo);
		} catch (Exception e) {
			throw new IllegalArgumentException("Motivo de baixa inválido: " + motivo);
		}

		StatusItem statusAnterior = item.getStatus();

		item.setStatus(StatusItem.BAIXADO);
		item.setDataBaixa(LocalDateTime.now());
		item.setMotivoBaixa(motivoBaixa);
		item.setObservacaoBaixa(observacao);
		item.setUsuarioBaixa(user.getRegistrationNumber());

		registerItemChange("Status", statusAnterior.name(), StatusItem.BAIXADO.name(), item.getPatrimonio(), user);

		repository.save(item);

		auditoriaService.registrar("Item", item.getId(), AcaoAuditoria.BAIXA, user, statusAnterior.name(),
				StatusItem.BAIXADO.name(), "Item baixado: " + item.getPatrimonio() + " (motivo: " + motivoBaixa + ")");
	}

	public List<Item> search(ItemDTO search) {
		try {
			Specification<Item> specification = (root, query, criteriaBuilder) -> {
				List<Predicate> predicates = new ArrayList<>();

				if (search.getMarca() != null) {
					predicates.add(criteriaBuilder.like(criteriaBuilder.upper(root.get("marca")),
							"%" + search.getMarca().toUpperCase() + "%"));
				}

				if (search.getModelo() != null) {
					predicates.add(criteriaBuilder.like(criteriaBuilder.upper(root.get("modelo")),
							"%" + search.getModelo().toUpperCase() + "%"));
				}

				if (search.getPatrimonio() != null) {
					predicates.add(criteriaBuilder.like(criteriaBuilder.upper(root.get("patrimonio")),
							"%" + search.getPatrimonio().toUpperCase() + "%"));
				}

				if (search.getDataAquisicao() != null) {
					predicates.add(criteriaBuilder.equal(root.get("dataAquisicao"), search.getDataAquisicao()));
				}

				if (search.getFornecedor() != null) {
					predicates.add(criteriaBuilder.like(criteriaBuilder.upper(root.get("fornecedor")),
							"%" + search.getFornecedor().toUpperCase() + "%"));
				}

				if (search.getLocalizacaoId() != null) {
					predicates.add(criteriaBuilder.equal(root.get("localizacao").get("id"), search.getLocalizacaoId()));
				}

				if (search.getStatus() != null) {
					predicates.add(criteriaBuilder.equal(root.get("status"), StatusItem.valueOf(search.getStatus())));
				} else {
					// Consulta padrão ignora itens baixados; uso administrativo deve filtrar status=BAIXADO explicitamente.
					predicates.add(criteriaBuilder.notEqual(root.get("status"), StatusItem.BAIXADO));
				}

				if (search.getUnidadeResponsavelId() != null) {
					predicates.add(criteriaBuilder.equal(root.get("unidadeResponsavel").get("id"), search.getUnidadeResponsavelId()));
				}

				if (search.getCategoriaId() != null) {
					predicates.add(criteriaBuilder.equal(root.get("categoria").get("id"), search.getCategoriaId()));
				}

				if (search.getNumeroSerie() != null) {
					predicates.add(criteriaBuilder.like(criteriaBuilder.upper(root.get("numeroSerie")),
							"%" + search.getNumeroSerie().toUpperCase() + "%"));
				}

				if (search.getDescricao() != null) {
					predicates.add(criteriaBuilder.like(criteriaBuilder.upper(root.get("descricao")),
							"%" + search.getDescricao().toUpperCase() + "%"));
				}

				return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
			};

			return repository.findAll(specification);

		} catch (Exception e) {
			throw new RuntimeException("Falha ao pesquisar por um item!");
		}

	}

	public Item getItem(Long id) {
		return repository.findById(id).orElse(null);
	}

	/**
	 * Inventário paginado com os mesmos filtros da tela: marca, categoria, status, unidade e
	 * localização por igualdade (nome); modelo, patrimônio e série por "contém".
	 * Localização "Não definida" = item sem localização.
	 */
	public org.springframework.data.domain.Page<Item> paginar(Map<String, String> f, int pagina, int tamanho) {
		Specification<Item> spec = (root, query, cb) -> {
			List<Predicate> p = new ArrayList<>();
			if (temValor(f, "brand")) p.add(cb.equal(root.get("marca"), f.get("brand")));
			if (temValor(f, "category")) p.add(cb.equal(root.get("categoria").get("nome"), f.get("category")));
			if (temValor(f, "status")) p.add(cb.equal(root.get("status"), StatusItem.valueOf(f.get("status"))));
			if (temValor(f, "unit")) p.add(cb.equal(root.get("unidadeResponsavel").get("nome"), f.get("unit")));
			if (temValor(f, "location")) {
				if ("Não definida".equals(f.get("location"))) p.add(cb.isNull(root.get("localizacao")));
				else p.add(cb.equal(root.join("localizacao", jakarta.persistence.criteria.JoinType.LEFT).get("nome"), f.get("location")));
			}
			if (temValor(f, "model")) p.add(cb.like(cb.lower(root.get("modelo")), "%" + f.get("model").toLowerCase() + "%"));
			if (temValor(f, "patrimonio")) p.add(cb.like(root.get("patrimonio"), "%" + f.get("patrimonio") + "%"));
			if (temValor(f, "serialNumber")) p.add(cb.like(cb.lower(root.get("numeroSerie")), "%" + f.get("serialNumber").toLowerCase() + "%"));
			return cb.and(p.toArray(new Predicate[0]));
		};
		return repository.findAll(spec, org.springframework.data.domain.PageRequest.of(Math.max(0, pagina - 1),
				Math.min(Math.max(tamanho, 1), 200), org.springframework.data.domain.Sort.by("id")));
	}

	/** Valores possíveis de cada filtro do inventário (antes calculados a partir da lista completa). */
	public Map<String, List<String>> opcoesDeFiltro() {
		Map<String, List<String>> opcoes = new java.util.LinkedHashMap<>();
		opcoes.put("brand", repository.marcasDistintas());
		opcoes.put("category", repository.categoriasDistintas());
		opcoes.put("status", repository.statusDistintos().stream().map(Enum::name).sorted().toList());
		opcoes.put("unit", repository.unidadesDistintas());
		List<String> locais = new ArrayList<>(repository.localizacoesDistintas());
		if (repository.countByLocalizacaoIsNull() > 0) {
			locais.add("Não definida");
			locais.sort(String::compareTo);
		}
		opcoes.put("location", locais);
		return opcoes;
	}

	public long totalDeItens() {
		return repository.count();
	}

	private static boolean temValor(Map<String, String> f, String chave) {
		return f.get(chave) != null && !f.get(chave).isBlank();
	}

	public Item getItemByPatrimonio(String patrimonio) {
		return repository.findByPatrimonio(patrimonio).orElse(null);
	}

	public List<Item> listarTodos(boolean incluirBaixados) {
		return incluirBaixados ? repository.findAll() : repository.findByStatusNot(StatusItem.BAIXADO);
	}

	public List<ItemChange> listarAlteracoes(Long id) {
		Item item = repository.findById(id).orElseThrow(() -> new RuntimeException("Item não encontrado"));
		return changeRepository.findByPatrimonyItemOrderByChangeDateTimeDesc(item.getPatrimonio());
	}

	/**
	 * Define ou remove quem está de posse do item, registrando a operação no histórico de
	 * movimentações. Tipo opcional (ATRIBUICAO, EMPRESTIMO, DEVOLUCAO); sem ele, texto vazio é
	 * devolução e texto preenchido é atribuição.
	 */
	@Transactional
	public Item atualizarResponsavelAtual(Long id, String texto, String tipo, Users user) {
		Item item = repository.findById(id).orElseThrow(() -> new RuntimeException("Item não encontrado"));

		if (item.getStatus() == StatusItem.BAIXADO) {
			throw new RuntimeException("Item baixado não pode ser alterado");
		}

		String novoResponsavel = (texto == null || texto.isBlank()) ? null : texto.trim();
		String operacao = tipo != null && !tipo.isBlank() ? tipo.trim().toUpperCase()
				: novoResponsavel == null ? "DEVOLUCAO" : "ATRIBUICAO";

		String rotulo = switch (operacao) {
			case "ATRIBUICAO" -> "Atribuição";
			case "EMPRESTIMO" -> "Empréstimo";
			case "DEVOLUCAO" -> "Devolução";
			default -> throw new RuntimeException("Tipo de operação inválido: " + tipo);
		};
		if (operacao.equals("DEVOLUCAO")) {
			if (item.getResponsavelAtual() == null) {
				throw new RuntimeException("O item não está com ninguém para ser devolvido.");
			}
			novoResponsavel = null;
		} else if (novoResponsavel == null) {
			throw new RuntimeException("Informe com quem o item ficará.");
		}

		String anterior = item.getResponsavelAtual();
		String unidadeAtual = descreverPosicao(item.getUnidadeResponsavel(), item.getLocalizacao());

		item.setResponsavelAtual(novoResponsavel);
		if (operacao.equals("EMPRESTIMO")) {
			item.setEmprestimoData(LocalDateTime.now());
			item.setEmprestimoDevolucaoPrevista(LocalDate.now().plusDays(parametroService.emprestimoPrazoDias()));
		} else {
			item.setEmprestimoData(null);
			item.setEmprestimoDevolucaoPrevista(null);
		}
		Item salvo = repository.save(item);

		registerItemChange("Responsável Atual", anterior != null ? anterior : "Nenhum",
				novoResponsavel != null ? novoResponsavel : "Nenhum", item.getPatrimonio(), user);

		registrarMovimentacao(salvo, rotulo,
				anterior != null ? anterior : unidadeAtual, null,
				novoResponsavel != null ? novoResponsavel : unidadeAtual, null, user);

		auditoriaService.registrar("Item", salvo.getId(), AcaoAuditoria.ATUALIZACAO, user, anterior, novoResponsavel,
				rotulo + " do item " + salvo.getPatrimonio()
						+ (novoResponsavel != null ? " para " + novoResponsavel : (anterior != null ? " (estava com " + anterior + ")" : "")));

		return salvo;
	}

	/** Status permitido no cadastro: o informado pelo formulário, exceto estados controlados por fluxos. */
	private StatusItem statusInicial(String status) {
		if (status == null || status.isBlank()) {
			return StatusItem.REGISTRADO;
		}
		StatusItem informado = StatusItem.valueOf(status);
		if (informado == StatusItem.BAIXADO) {
			throw new RuntimeException("Um item não pode ser cadastrado já baixado; use a operação de baixa.");
		}
		if (informado == StatusItem.TRANSFERIDO) {
			throw new RuntimeException("O status Transferido é definido pelo fluxo de transferência.");
		}
		return informado;
	}

	private void registrarMovimentacao(Item item, String tipo, String origem, String localizacaoOrigem,
			String destino, String localizacaoDestino, Users user) {
		ItemMovementHistory movimentacao = new ItemMovementHistory();
		movimentacao.setItem(item);
		movimentacao.setMovementType(tipo);
		movimentacao.setPreviousOwner(origem);
		movimentacao.setPreviousUnitLocation(localizacaoOrigem);
		movimentacao.setNewOwner(destino);
		movimentacao.setNewUnitLocation(localizacaoDestino);
		movimentacao.setNameUser(user.getName() + " " + user.getLastName());
		movimentacao.setRegistrationUser(user.getRegistrationNumber());
		movimentacao.setMovementDateTime(LocalDateTime.now());
		historyRepository.save(movimentacao);
	}

	private static String descreverPosicao(UnidadeOrganizacional unidade, Localizacao localizacao) {
		String nomeUnidade = unidade != null ? unidade.getNome() : "Sem unidade";
		return localizacao != null ? nomeUnidade + " · " + localizacao.getNome() : nomeUnidade;
	}

	@Transactional
	public void updateItem(ItemDTO itemDto, Users user) {
		try {
			Optional<Item> optionalItem = repository.findById(itemDto.getId());
			if (optionalItem.isEmpty()) {
				throw new RuntimeException("Item não encontrado");
			}

			Item item = optionalItem.get();

			if (item.getStatus() == StatusItem.BAIXADO) {
				throw new RuntimeException("Item baixado não pode ser alterado");
			}

			UnidadeOrganizacional unidadeAntes = item.getUnidadeResponsavel();
			Localizacao localizacaoAntes = item.getLocalizacao();
			StatusItem statusAntes = item.getStatus();

			String patrimonio = item.getPatrimonio();
			if (itemDto.getPatrimonio() != null && !itemDto.getPatrimonio().isBlank()
					&& !itemDto.getPatrimonio().equals(patrimonio) && isPatrimonyInUse(itemDto.getPatrimonio())) {
				throw new RuntimeException("O número de patrimônio já está em uso por outro item.");
			}

			if (itemDto.getNumeroSerie() != null && !itemDto.getNumeroSerie().isBlank()
					&& !itemDto.getNumeroSerie().equals(item.getNumeroSerie()) && isSerialUnique(itemDto.getNumeroSerie())) {
				throw new RuntimeException("O Serial informado já está registrado em outro item.");
			}

			if (itemDto.getMarca() != null && !itemDto.getMarca().isEmpty()
					&& !itemDto.getMarca().equals(item.getMarca())) {
				registerItemChange("Marca", item.getMarca(), itemDto.getMarca(), item.getPatrimonio(), user);
				item.setMarca(itemDto.getMarca());
			}

			if (itemDto.getModelo() != null && !itemDto.getModelo().isEmpty()
					&& !itemDto.getModelo().equals(item.getModelo())) {
				registerItemChange("Modelo", item.getModelo(), itemDto.getModelo(), item.getPatrimonio(), user);
				item.setModelo(itemDto.getModelo());
			}

			if (itemDto.getDataAquisicao() != null
					&& !itemDto.getDataAquisicao().equals(item.getDataAquisicao())) {
				registerItemChange("Data de Aquisição", item.getDataAquisicao().toString(),
						itemDto.getDataAquisicao().toString(), item.getPatrimonio(), user);
				item.setDataAquisicao(itemDto.getDataAquisicao());
			}

			if (itemDto.getFornecedor() != null && !itemDto.getFornecedor().isEmpty()
					&& !itemDto.getFornecedor().equals(item.getFornecedor())) {
				registerItemChange("Fornecedor", item.getFornecedor(), itemDto.getFornecedor(), item.getPatrimonio(),
						user);
				item.setFornecedor(itemDto.getFornecedor());
			}

			if (itemDto.getValorAquisicao() != null
					&& !itemDto.getValorAquisicao().equals(item.getValorAquisicao())) {
				registerItemChange("Valor de Aquisição",
						item.getValorAquisicao() != null ? item.getValorAquisicao().toString() : "Nenhum",
						itemDto.getValorAquisicao().toString(), item.getPatrimonio(), user);
				item.setValorAquisicao(itemDto.getValorAquisicao());
			}

			if (itemDto.getLocalizacaoId() != null
					&& (item.getLocalizacao() == null || !itemDto.getLocalizacaoId().equals(item.getLocalizacao().getId()))) {
				Localizacao novaLocalizacao = buscarLocalizacaoSeInformada(itemDto.getLocalizacaoId());
				String localizacaoAnterior = item.getLocalizacao() != null ? item.getLocalizacao().getNome() : "Nenhuma";
				registerItemChange("Localização", localizacaoAnterior, novaLocalizacao.getNome(),
						item.getPatrimonio(), user);
				item.setLocalizacao(novaLocalizacao);
			}

			if (itemDto.getStatus() != null && !itemDto.getStatus().isEmpty()) {
				StatusItem novoStatus = StatusItem.valueOf(itemDto.getStatus());
				if (novoStatus != item.getStatus()) {
					if (novoStatus == StatusItem.BAIXADO) {
						throw new RuntimeException("Use a operação de baixa para encerrar o ciclo de vida do item");
					}
					registerItemChange("Status", item.getStatus().name(), novoStatus.name(), item.getPatrimonio(), user);
					item.setStatus(novoStatus);
				}
			}

			if (itemDto.getCondicao() != null && !itemDto.getCondicao().isEmpty()) {
				CondicaoItem novaCondicao = CondicaoItem.valueOf(itemDto.getCondicao());
				if (novaCondicao != item.getCondicao()) {
					registerItemChange("Condição", item.getCondicao().name(), novaCondicao.name(), item.getPatrimonio(), user);
					item.setCondicao(novaCondicao);
				}
			}

			if (itemDto.getUnidadeResponsavelId() != null
					&& !itemDto.getUnidadeResponsavelId().equals(item.getUnidadeResponsavel().getId())) {
				UnidadeOrganizacional novaUnidade = buscarUnidadeOuFalhar(itemDto.getUnidadeResponsavelId());
				registerItemChange("Unidade Responsável", item.getUnidadeResponsavel().getNome(), novaUnidade.getNome(),
						item.getPatrimonio(), user);
				item.setUnidadeResponsavel(novaUnidade);
			}

			if (itemDto.getCategoriaId() != null
					&& !itemDto.getCategoriaId().equals(item.getCategoria().getId())) {
				CategoriaItem novaCategoria = buscarCategoriaOuFalhar(itemDto.getCategoriaId());
				registerItemChange("Categoria", item.getCategoria().getNome(), novaCategoria.getNome(),
						item.getPatrimonio(), user);
				item.setCategoria(novaCategoria);
			}

			if (itemDto.getNumeroSerie() != null && !itemDto.getNumeroSerie().isEmpty()
					&& !itemDto.getNumeroSerie().equals(item.getNumeroSerie())) {
				registerItemChange("Número de Série", item.getNumeroSerie(), itemDto.getNumeroSerie(),
						item.getPatrimonio(), user);
				item.setNumeroSerie(itemDto.getNumeroSerie());
			}

			if (itemDto.getDescricao() != null && !itemDto.getDescricao().isEmpty()
					&& !itemDto.getDescricao().equals(item.getDescricao())) {
				registerItemChange("Descrição", item.getDescricao(), itemDto.getDescricao(),
						item.getPatrimonio(), user);
				item.setDescricao(itemDto.getDescricao());
			}

			if (itemDto.getPatrimonio() != null && !itemDto.getPatrimonio().isEmpty()
					&& !itemDto.getPatrimonio().equals(item.getPatrimonio())) {
				registerItemChange("Patrimônio", item.getPatrimonio(), itemDto.getPatrimonio(), item.getPatrimonio(),
						user);
				item.setPatrimonio(itemDto.getPatrimonio());
			}
			repository.save(item);

			registrarMovimentacoesDaAtualizacao(item, unidadeAntes, localizacaoAntes, statusAntes, user);

			auditoriaService.registrar("Item", item.getId(), AcaoAuditoria.ATUALIZACAO, user, null, null,
					"Item atualizado: " + item.getPatrimonio());
		} catch (RuntimeException e) {
			throw e;
		} catch (Exception e) {
			throw new RuntimeException("Falha ao atualizar o item", e);
		}

	}

	/**
	 * Mudanças físicas feitas pela edição do item (unidade, localização, entrada e saída de
	 * manutenção) entram no histórico de movimentações, como as transferências.
	 */
	private void registrarMovimentacoesDaAtualizacao(Item item, UnidadeOrganizacional unidadeAntes,
			Localizacao localizacaoAntes, StatusItem statusAntes, Users user) {
		UnidadeOrganizacional unidadeDepois = item.getUnidadeResponsavel();
		Localizacao localizacaoDepois = item.getLocalizacao();
		boolean mudouUnidade = !Objects.equals(idDe(unidadeAntes), idDe(unidadeDepois));
		boolean mudouLocalizacao = !Objects.equals(idDe(localizacaoAntes), idDe(localizacaoDepois));

		if (mudouUnidade || mudouLocalizacao) {
			String tipo = mudouUnidade && mudouLocalizacao ? "Alteração de unidade e localização"
					: mudouUnidade ? "Alteração de unidade" : "Alteração de localização";
			registrarMovimentacao(item, tipo,
					nomeDe(unidadeAntes), localizacaoAntes != null ? localizacaoAntes.getNome() : null,
					nomeDe(unidadeDepois), localizacaoDepois != null ? localizacaoDepois.getNome() : null, user);
		}

		StatusItem statusDepois = item.getStatus();
		String posicao = descreverPosicao(unidadeDepois, localizacaoDepois);
		if (statusDepois == StatusItem.MANUTENCAO && statusAntes != StatusItem.MANUTENCAO) {
			registrarMovimentacao(item, "Entrada em manutenção", posicao, null, "Manutenção", null, user);
		} else if (statusAntes == StatusItem.MANUTENCAO && statusDepois != StatusItem.MANUTENCAO) {
			registrarMovimentacao(item, "Retorno de manutenção", "Manutenção", null, posicao, null, user);
		}
	}

	private static Long idDe(UnidadeOrganizacional u) {
		return u != null ? u.getId() : null;
	}

	private static Long idDe(Localizacao l) {
		return l != null ? l.getId() : null;
	}

	private static String nomeDe(UnidadeOrganizacional u) {
		return u != null ? u.getNome() : "Sem unidade";
	}

	public boolean isPatrimonyInUse(String numeroPatrimonio) {
        return repository.findByPatrimonio(numeroPatrimonio).isPresent();
	}

	public boolean isSerialUnique(String serial) {
        return repository.findByNumeroSerie(serial).isPresent();
	}

	private CategoriaItem buscarCategoriaOuFalhar(Long categoriaId) {
		if (categoriaId == null) {
			throw new RuntimeException("Categoria do item é obrigatória");
		}
		return categoriaRepository.findById(categoriaId)
				.orElseThrow(() -> new RuntimeException("Categoria não encontrada"));
	}

	private UnidadeOrganizacional buscarUnidadeOuFalhar(Long unidadeId) {
		if (unidadeId == null) {
			throw new RuntimeException("Unidade responsável pelo item é obrigatória");
		}
		return unidadeRepository.findById(unidadeId)
				.orElseThrow(() -> new RuntimeException("Unidade organizacional não encontrada"));
	}

	private Localizacao buscarLocalizacaoSeInformada(Long localizacaoId) {
		if (localizacaoId == null) {
			return null;
		}
		return localizacaoRepository.findById(localizacaoId)
				.orElseThrow(() -> new RuntimeException("Localização não encontrada"));
	}

	@Transactional
	public void registerItemChange(String attributeName, String oldValue, String newValue, String patrimony,
			Users user) {
		try {
			if (attributeName == null || attributeName.isBlank() || oldValue == null || oldValue.isBlank()
					|| newValue == null || newValue.isBlank() || patrimony == null || patrimony.isBlank()
					|| user == null) {
				throw new IllegalArgumentException("Argumentos inválidos para registrar a mudança do item.");
			}

			ItemChange changeLog = new ItemChange();
			changeLog.setPatrimonyItem(patrimony);
			changeLog.setAttributeName(attributeName);
			changeLog.setOldValue(oldValue);
			changeLog.setNewValue(newValue);
			changeLog.setChangeDateTime(LocalDateTime.now());
			changeLog.setUserRegistration(user.getRegistrationNumber());
			changeLog.setUserName(user.getName() + " " + user.getLastName());

			changeRepository.save(changeLog);

		} catch (DataAccessException e) {
			throw new RuntimeException("Falha ao registrar mudança do item: " + e.getMessage());
		} catch (IllegalArgumentException e) {
			throw e;
		} catch (Exception e) {
			throw new RuntimeException("Falha ao registrar mudança do item.");
		}
	}

	public byte[] generateMovimentReport(LocalDateTime startDate, LocalDateTime endDate) {
		List<ItemMovementHistory> history = historyRepository.findByMovementDateTimeBetween(startDate, endDate);
		if (history.isEmpty()) {
			throw new RuntimeException("Não há registros de movimento dentro do período especificado.");
		}

		DateTimeFormatter targetFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

		Context contexto = new Context();
		contexto.setVariable("dataInicial", startDate.format(targetFormatter));
		contexto.setVariable("dataFinal", endDate.format(targetFormatter));
		contexto.setVariable("movimentacoes", history);

		String html = templateEngine.process("relatorio-movimentacao", contexto);
		return geradorPdf.gerarPdfAPartirDeHtml(html);
	}

	public byte[] generateChangeReport(LocalDateTime startDate, LocalDateTime endDate) {
		List<ItemChange> history = changeRepository.findByChangeDateTimeBetween(startDate, endDate);
		if (history.isEmpty()) {
			throw new RuntimeException("Não há registros de movimento dentro do período especificado.");
		}

		DateTimeFormatter targetFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

		Context contexto = new Context();
		contexto.setVariable("dataInicial", startDate.format(targetFormatter));
		contexto.setVariable("dataFinal", endDate.format(targetFormatter));
		contexto.setVariable("alteracoes", history);

		String html = templateEngine.process("relatorio-alteracoes", contexto);
		return geradorPdf.gerarPdfAPartirDeHtml(html);
	}

	public List<UnidadeOrganizacional> getUnidadesRaiz() {
		return unidadeRepository.findByUnidadePaiIsNullAndAtivaTrue();
	}

	public List<UnidadeOrganizacional> getSubunidades(Long unidadePaiId) {
		return unidadeRepository.findByUnidadePaiIdAndAtivaTrue(unidadePaiId);
	}

	public List<ItemsCount> getItemQuantity(Long unidadeId, Long localizacaoId) {
	    List<Item> items = repository.findByUnidadeResponsavelIdAndLocalizacaoIdAndStatusNot(unidadeId, localizacaoId, StatusItem.BAIXADO);

	    Map<QuantityMap, Long> itemCountMap = items.stream()
	            .collect(Collectors.groupingBy(item -> new QuantityMap(
	                    item.getModelo().trim(),
	                    item.getMarca().trim(),
	                    item.getCategoria().getNome().trim()),
	                    Collectors.counting()));

	    List<ItemsCount> itemsCountList = itemCountMap.entrySet().stream()
	            .map(entry -> {
	                QuantityMap key = entry.getKey();
	                return new ItemsCount(
	                        key.getModel(),
	                        key.getBrand(),
	                        key.getCategory(),
	                        entry.getValue());
	            })
	            .collect(Collectors.toList());

	    return itemsCountList;
	}

	public List<QuantityDetailed> getQuantityDetailed(Long unidadeId, Long localizacaoId) {
		List<Item> items = repository.findByUnidadeResponsavelIdAndLocalizacaoIdAndStatusNot(unidadeId, localizacaoId, StatusItem.BAIXADO);

	    return items.stream()
	            .map(item -> new QuantityDetailed(
	                    item.getMarca(),
	                    item.getModelo(),
	                    item.getPatrimonio(),
	                    item.getNumeroSerie()
	                ))
	                .collect(Collectors.toList());
	}

	public List<UnitItemCount> getItemQuantityByClient(Long unidadeId) {
	    List<Item> items = repository.findByUnidadeResponsavelIdAndStatusNot(unidadeId, StatusItem.BAIXADO);

	    Map<String, Map<QuantityMap, Long>> groupedByUnit = items.stream()
	            .collect(Collectors.groupingBy(item -> item.getLocalizacao() != null ? item.getLocalizacao().getNome() : "Sem localização",
	                    Collectors.groupingBy(item -> new QuantityMap(
	                            item.getModelo().trim(),
	                            item.getMarca().trim(),
	                            item.getCategoria().getNome().trim()),
	                            Collectors.counting())));

	    List<UnitItemCount> unitItemCountList = groupedByUnit.entrySet().stream()
	            .flatMap(unitEntry -> unitEntry.getValue().entrySet().stream()
	                    .map(entry -> {
	                        QuantityMap key = entry.getKey();
	                        return new UnitItemCount(
	                                unitEntry.getKey(),
	                                key.getModel(),
	                                key.getBrand(),
	                                key.getCategory(),
	                                entry.getValue());
	                    }))
	            .collect(Collectors.toList());

	    return unitItemCountList;
	}

}

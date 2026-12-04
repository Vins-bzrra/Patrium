package com.vins.patrium.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.vins.patrium.dto.ChamadoCreateDTO;
import com.vins.patrium.entity.AcaoAuditoria;
import com.vins.patrium.entity.CategoriaChamado;
import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.ComentarioChamado;
import com.vins.patrium.entity.Item;
import com.vins.patrium.entity.PrioridadeChamado;
import com.vins.patrium.entity.StatusChamado;
import com.vins.patrium.entity.StatusItem;
import com.vins.patrium.entity.TipoComentarioChamado;
import com.vins.patrium.entity.UnidadeOrganizacional;
import com.vins.patrium.entity.UserRole;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.ChamadoRepository;
import com.vins.patrium.repository.ComentarioChamadoRepository;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.repository.UnidadeOrganizacionalRepository;
import com.vins.patrium.repository.UsersRepository;

import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;

/**
 * Concentra o ciclo de vida do chamado. As transições válidas ficam explícitas em um mapa
 * de estados, para impedir mudanças de status arbitrárias (ex.: FECHADO -> EM_ANDAMENTO
 * direto, que deve obrigatoriamente passar por REABERTO).
 */
@Service
@AllArgsConstructor
public class ChamadoService {

	private static final Map<StatusChamado, Set<StatusChamado>> TRANSICOES_VALIDAS = Map.of(
			StatusChamado.ABERTO, Set.of(StatusChamado.EM_ANDAMENTO, StatusChamado.CANCELADO),
			StatusChamado.EM_ANDAMENTO, Set.of(StatusChamado.AGUARDANDO, StatusChamado.RESOLVIDO, StatusChamado.CANCELADO),
			StatusChamado.AGUARDANDO, Set.of(StatusChamado.EM_ANDAMENTO, StatusChamado.RESOLVIDO, StatusChamado.CANCELADO),
			StatusChamado.RESOLVIDO, Set.of(StatusChamado.FECHADO, StatusChamado.EM_ANDAMENTO, StatusChamado.REABERTO),
			StatusChamado.FECHADO, Set.of(StatusChamado.REABERTO),
			StatusChamado.REABERTO, Set.of(StatusChamado.EM_ANDAMENTO),
			StatusChamado.CANCELADO, Set.of());

	private ChamadoRepository repository;
	private ComentarioChamadoRepository comentarioRepository;
	private ItemRepository itemRepository;
	private UnidadeOrganizacionalRepository unidadeRepository;
	private UsersRepository usersRepository;
	private AuditoriaService auditoriaService;

	@Transactional
	public Chamado abrir(ChamadoCreateDTO dto, Users solicitante) {
		validarTexto(dto.getTitulo(), "O título", 255);
		validarTexto(dto.getDescricao(), "A descrição", 1000);
		Chamado chamado = new Chamado();
		chamado.setTitulo(dto.getTitulo());
		chamado.setDescricao(dto.getDescricao());
		chamado.setPrioridade(dto.getPrioridade() != null ? PrioridadeChamado.valueOf(dto.getPrioridade()) : PrioridadeChamado.MEDIA);
		chamado.setCategoria(dto.getCategoria() != null ? CategoriaChamado.valueOf(dto.getCategoria()) : CategoriaChamado.OUTROS);
		chamado.setSolicitante(solicitante);
		chamado.setStatus(StatusChamado.ABERTO);
		chamado.setDataAbertura(LocalDateTime.now());

		boolean externo = solicitante.getUserRole() == UserRole.USER;
		if (externo && solicitante.getUnidade() == null) {
			throw new RuntimeException("Seu usuário ainda não tem uma unidade definida. Fale com o administrador.");
		}

		boolean substituicao = chamado.getCategoria() == CategoriaChamado.SUBSTITUICAO;
		List<Long> idsDosItens = new ArrayList<>();
		if (dto.getItemIds() != null) {
			idsDosItens.addAll(dto.getItemIds());
		}
		if (dto.getItemId() != null && !idsDosItens.contains(dto.getItemId())) {
			idsDosItens.add(0, dto.getItemId());
		}
		if (substituicao && idsDosItens.isEmpty()) {
			throw new RuntimeException("Informe o bem que precisa ser substituído.");
		}
		if (!substituicao && idsDosItens.size() > 1) {
			throw new RuntimeException("Só chamados de substituição podem informar mais de um bem.");
		}

		Item item = null;
		for (Long itemId : idsDosItens) {
			Item validado = itemRepository.findById(itemId)
					.orElseThrow(() -> new RuntimeException("Item não encontrado"));
			if (validado.getStatus() == StatusItem.BAIXADO) {
				throw new RuntimeException("O item " + validado.getPatrimonio() + " está baixado.");
			}
			// Cliente externo só relaciona itens da própria unidade (ou de subunidades dela).
			if (externo && (validado.getUnidadeResponsavel() == null
					|| !unidadeEDescendentes(solicitante.getUnidade().getId()).contains(validado.getUnidadeResponsavel().getId()))) {
				throw new RuntimeException("Item não encontrado");
			}
			if (item == null) {
				item = validado;
			}
			if (substituicao) {
				chamado.getItensSubstituicao().add(validado);
			}
		}
		chamado.setItem(item);

		// Unidade: a do cliente externo é sempre a dele; para a equipe interna, a informada ou, na falta, a do item.
		if (externo) {
			chamado.setUnidade(solicitante.getUnidade());
		} else if (dto.getUnidadeId() != null) {
			UnidadeOrganizacional unidade = unidadeRepository.findById(dto.getUnidadeId())
					.orElseThrow(() -> new RuntimeException("Unidade organizacional não encontrada"));
			chamado.setUnidade(unidade);
		} else if (item != null) {
			chamado.setUnidade(item.getUnidadeResponsavel());
		}

		Chamado salvo = repository.save(chamado);

		auditoriaService.registrar("Chamado", salvo.getId(), AcaoAuditoria.CRIACAO, solicitante, null,
				StatusChamado.ABERTO.name(), "Chamado aberto: " + salvo.getTitulo());

		return salvo;
	}

	/**
	 * Itens que podem ser relacionados a um novo chamado (exceto baixados). Cliente externo: só os
	 * da própria unidade e subunidades. Equipe interna: todos, ou só os da unidade informada.
	 * Busca por patrimônio, marca, modelo, nº de série ou descrição; sem termo, lista os primeiros.
	 */
	public List<Item> itensParaChamado(Users user, String termo, Long unidadeId) {
		Long unidadeBase = user.getUserRole() == UserRole.USER
				? (user.getUnidade() != null ? user.getUnidade().getId() : null)
				: unidadeId;
		if (user.getUserRole() == UserRole.USER && unidadeBase == null) {
			return List.of();
		}
		List<Long> unidades = unidadeBase != null ? unidadeEDescendentes(unidadeBase) : null;
		String like = termo == null || termo.isBlank() ? null : "%" + termo.trim().toLowerCase() + "%";
		org.springframework.data.jpa.domain.Specification<Item> spec = (root, query, cb) -> {
			List<jakarta.persistence.criteria.Predicate> p = new java.util.ArrayList<>();
			p.add(cb.notEqual(root.get("status"), StatusItem.BAIXADO));
			if (unidades != null) p.add(root.get("unidadeResponsavel").get("id").in(unidades));
			if (like != null) {
				p.add(cb.or(cb.like(cb.lower(root.get("patrimonio")), like), cb.like(cb.lower(root.get("marca")), like),
						cb.like(cb.lower(root.get("modelo")), like), cb.like(cb.lower(cb.coalesce(root.get("numeroSerie"), "")), like),
						cb.like(cb.lower(cb.coalesce(root.get("descricao"), "")), like)));
			}
			return cb.and(p.toArray(new jakarta.persistence.criteria.Predicate[0]));
		};
		return itemRepository.findAll(spec, org.springframework.data.domain.PageRequest.of(0, 20,
				org.springframework.data.domain.Sort.by("patrimonio"))).getContent();
	}

	private List<Long> unidadeEDescendentes(Long raiz) {
		List<UnidadeOrganizacional> todas = unidadeRepository.findAll();
		List<Long> ids = new java.util.ArrayList<>(List.of(raiz));
		for (int i = 0; i < ids.size(); i++) {
			Long atual = ids.get(i);
			for (UnidadeOrganizacional u : todas) {
				if (u.getUnidadePai() != null && atual.equals(u.getUnidadePai().getId()) && !ids.contains(u.getId())) {
					ids.add(u.getId());
				}
			}
		}
		return ids;
	}

	/** Registra na linha do tempo do chamado um evento vindo de outro módulo (ex.: transferência). */
	@Transactional
	public void anotar(Chamado chamado, String texto, Users ator) {
		registrarEvento(chamado, ator, texto);
		repository.save(chamado);
	}

	/** Uma transferência só pode ser aberta a partir de um chamado ainda em aberto. */
	public Chamado buscarParaAbrirTransferencia(Long id) {
		Chamado chamado = buscarOuFalhar(id);
		if (chamado.getStatus() == StatusChamado.FECHADO || chamado.getStatus() == StatusChamado.CANCELADO) {
			throw new RuntimeException("Não é possível abrir transferência a partir de um chamado fechado ou cancelado.");
		}
		return chamado;
	}

	@Transactional
	public Chamado atribuir(Long id, Long responsavelId, Users ator) {
		Chamado chamado = buscarOuFalhar(id);
		Users responsavel = usersRepository.findById(responsavelId)
				.orElseThrow(() -> new RuntimeException("Usuário responsável não encontrado"));

		chamado.setResponsavel(responsavel);
		registrarEvento(chamado, ator, "Atribuído a " + responsavel.getName() + " " + responsavel.getLastName());

		return repository.save(chamado);
	}

	@Transactional
	public Chamado iniciar(Long id, Users ator) {
		return transicionar(id, StatusChamado.EM_ANDAMENTO, ator);
	}

	@Transactional
	public Chamado aguardar(Long id, Users ator) {
		return transicionar(id, StatusChamado.AGUARDANDO, ator);
	}

	@Transactional
	public Chamado resolver(Long id, String solucao, Users ator) {
		Chamado chamado = transicionar(id, StatusChamado.RESOLVIDO, ator);
		chamado.setSolucao(solucao);
		return repository.save(chamado);
	}

	@Transactional
	public Chamado fechar(Long id, String motivo, Users ator, boolean podeAtualizar) {
		if (!podeAtualizar) {
			exigirSolicitante(id, ator, Set.of(StatusChamado.RESOLVIDO));
		}
		Chamado chamado = transicionar(id, StatusChamado.FECHADO, ator);
		chamado.setMotivoEncerramento(motivo);
		chamado.setDataFechamento(LocalDateTime.now());
		return repository.save(chamado);
	}

	@Transactional
	public Chamado reabrir(Long id, String motivo, Users ator, boolean podeAtualizar) {
		if (!podeAtualizar) {
			exigirSolicitante(id, ator, Set.of(StatusChamado.RESOLVIDO));
		}
		Chamado chamado = transicionar(id, StatusChamado.REABERTO, ator);
		registrarEvento(chamado, ator, "Motivo da reabertura: " + motivo);
		return repository.save(chamado);
	}

	@Transactional
	public Chamado cancelar(Long id, String motivo, Users ator, boolean podeAtualizar) {
		if (!podeAtualizar) {
			exigirSolicitante(id, ator, Set.of(StatusChamado.ABERTO));
		}
		Chamado chamado = transicionar(id, StatusChamado.CANCELADO, ator);
		chamado.setMotivoEncerramento(motivo);
		chamado.setDataFechamento(LocalDateTime.now());
		return repository.save(chamado);
	}

	@Transactional
	public Chamado comentar(Long id, String texto, Users autor) {
		validarTexto(texto, "O comentário", 1000);
		Chamado chamado = buscarVisivel(id, autor);

		if (chamado.getStatus() == StatusChamado.FECHADO || chamado.getStatus() == StatusChamado.CANCELADO) {
			throw new RuntimeException("Não é possível comentar um chamado fechado ou cancelado. Reabra o chamado primeiro.");
		}

		ComentarioChamado comentario = new ComentarioChamado();
		comentario.setChamado(chamado);
		comentario.setAutor(autor);
		comentario.setTexto(texto);
		comentario.setTipo(TipoComentarioChamado.COMENTARIO);
		comentario.setDataHora(LocalDateTime.now());
		chamado.getComentarios().add(comentario);

		return repository.save(chamado);
	}

	public Chamado buscar(Long id) {
		return buscarOuFalhar(id);
	}

	/** Usuário externo (USER) só enxerga os chamados que ele mesmo abriu; para ele, os demais "não existem". */
	public Chamado buscarVisivel(Long id, Users user) {
		Chamado chamado = buscarOuFalhar(id);
		if (!podeVer(chamado, user)) {
			throw new RuntimeException("Chamado não encontrado");
		}
		return chamado;
	}

	public static boolean podeVer(Chamado chamado, Users user) {
		return user.getUserRole() != UserRole.USER
				|| (chamado.getSolicitante() != null && chamado.getSolicitante().getId().equals(user.getId()));
	}

	public List<Chamado> listarAbertos() {
		return repository.findByStatusNotIn(List.of(StatusChamado.FECHADO, StatusChamado.CANCELADO));
	}

	public List<Chamado> listarEncerrados() {
		return repository.findByStatusIn(List.of(StatusChamado.FECHADO, StatusChamado.CANCELADO));
	}

	public List<Chamado> listarVisiveis(Users user) {
		return user.getUserRole() == UserRole.USER ? repository.findBySolicitanteId(user.getId()) : repository.findAll();
	}

	/**
	 * Chamados visíveis ao usuário, mais recentes primeiro. Filtros: status, priority, category,
	 * responsible (id) e from/to (yyyy-MM-dd, data de abertura). Com somenteIds, restringe a esses chamados.
	 */
	public Page<Chamado> paginar(Users user, Map<String, String> f, Collection<Long> somenteIds, int pagina, int tamanho) {
		Specification<Chamado> spec = (root, query, cb) -> {
			List<Predicate> p = new ArrayList<>();
			if (user.getUserRole() == UserRole.USER) p.add(cb.equal(root.get("solicitante").get("id"), user.getId()));
			if (somenteIds != null) p.add(somenteIds.isEmpty() ? cb.disjunction() : root.get("id").in(somenteIds));
			if (temValor(f, "status")) p.add(cb.equal(root.get("status"), StatusChamado.valueOf(f.get("status"))));
			if (temValor(f, "priority")) p.add(cb.equal(root.get("prioridade"), PrioridadeChamado.valueOf(f.get("priority"))));
			if (temValor(f, "category")) p.add(cb.equal(root.get("categoria"), CategoriaChamado.valueOf(f.get("category"))));
			if (temValor(f, "responsible")) p.add(cb.equal(root.get("responsavel").get("id"), Long.valueOf(f.get("responsible"))));
			if (temValor(f, "from")) p.add(cb.greaterThanOrEqualTo(root.get("dataAbertura"), LocalDate.parse(f.get("from")).atStartOfDay()));
			if (temValor(f, "to")) p.add(cb.lessThan(root.get("dataAbertura"), LocalDate.parse(f.get("to")).plusDays(1).atStartOfDay()));
			return cb.and(p.toArray(new Predicate[0]));
		};
		return repository.findAll(spec, PageRequest.of(Math.max(0, pagina - 1), Math.min(Math.max(tamanho, 1), 200),
				Sort.by(Sort.Direction.DESC, "id")));
	}

	public long totalVisivel(Users user) {
		return user.getUserRole() == UserRole.USER ? repository.countBySolicitanteId(user.getId()) : repository.count();
	}

	private static boolean temValor(Map<String, String> f, String chave) {
		return f.get(chave) != null && !f.get(chave).isBlank();
	}

	public List<ComentarioChamado> listarComentarios(Long id, Users user) {
		buscarVisivel(id, user);
		return comentarioRepository.findByChamadoIdOrderByDataHoraAsc(id);
	}

	/** O solicitante pode confirmar/reabrir um chamado resolvido ou cancelar um que ninguém começou a atender. */
	private void exigirSolicitante(Long id, Users ator, Set<StatusChamado> statusPermitidos) {
		Chamado chamado = buscarOuFalhar(id);
		boolean solicitante = chamado.getSolicitante() != null && chamado.getSolicitante().getId().equals(ator.getId());
		if (!solicitante) {
			throw new RuntimeException("Chamado não encontrado");
		}
		if (!statusPermitidos.contains(chamado.getStatus())) {
			throw new RuntimeException("Esta ação não está disponível para o chamado no status atual.");
		}
	}

	private static void validarTexto(String texto, String campo, int maximo) {
		if (texto == null || texto.isBlank()) {
			throw new RuntimeException(campo + " é obrigatório.");
		}
		if (texto.length() > maximo) {
			throw new RuntimeException(campo + " deve ter no máximo " + maximo + " caracteres.");
		}
	}

	private Chamado transicionar(Long id, StatusChamado novoStatus, Users ator) {
		Chamado chamado = buscarOuFalhar(id);
		StatusChamado statusAtual = chamado.getStatus();

		Set<StatusChamado> permitidos = TRANSICOES_VALIDAS.getOrDefault(statusAtual, Set.of());
		if (!permitidos.contains(novoStatus)) {
			throw new RuntimeException("Transição inválida: " + statusAtual + " -> " + novoStatus);
		}

		chamado.setStatus(novoStatus);
		registrarEvento(chamado, ator, "Status alterado de " + statusAtual + " para " + novoStatus);

		auditoriaService.registrar("Chamado", chamado.getId(), AcaoAuditoria.MUDANCA_STATUS, ator,
				statusAtual.name(), novoStatus.name(), "Chamado #" + chamado.getId() + ": " + statusAtual + " -> " + novoStatus);

		return chamado;
	}

	private void registrarEvento(Chamado chamado, Users ator, String texto) {
		ComentarioChamado evento = new ComentarioChamado();
		evento.setChamado(chamado);
		evento.setAutor(ator);
		evento.setTexto(texto);
		evento.setTipo(TipoComentarioChamado.MUDANCA_STATUS);
		evento.setDataHora(LocalDateTime.now());
		chamado.getComentarios().add(evento);
	}

	private Chamado buscarOuFalhar(Long id) {
		return repository.findById(id).orElseThrow(() -> new RuntimeException("Chamado não encontrado"));
	}
}

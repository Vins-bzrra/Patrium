package com.vins.patrium.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import org.springframework.stereotype.Service;

import com.vins.patrium.entity.AcaoAuditoria;
import com.vins.patrium.entity.EventoAuditoria;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.EventoAuditoriaRepository;

import lombok.AllArgsConstructor;

/**
 * Ponto único para registrar eventos de auditoria entre módulos. Chamado a partir dos
 * services de domínio (Item, Transferencia, Chamado, Unidade, Localizacao, Categoria, Users)
 * dentro da mesma transação da operação que está sendo auditada.
 */
@Service
@AllArgsConstructor
public class AuditoriaService {

	private EventoAuditoriaRepository repository;

	public void registrar(String tipoEntidade, Long entidadeId, AcaoAuditoria acao, Users ator,
			String valorAnterior, String valorNovo, String descricao) {
		EventoAuditoria evento = new EventoAuditoria();
		evento.setTipoEntidade(tipoEntidade);
		evento.setEntidadeId(entidadeId);
		evento.setAcao(acao);
		evento.setAtor(ator);
		evento.setAtorMatricula(ator.getRegistrationNumber());
		evento.setAtorNome(ator.getName() + " " + ator.getLastName());
		evento.setValorAnterior(valorAnterior);
		evento.setValorNovo(valorNovo);
		evento.setDescricao(descricao);
		evento.setDataHora(LocalDateTime.now());

		repository.save(evento);
	}

	public List<EventoAuditoria> historicoDaEntidade(String tipoEntidade, Long entidadeId) {
		return repository.findByTipoEntidadeAndEntidadeIdOrderByDataHoraDesc(tipoEntidade, entidadeId);
	}

	public List<EventoAuditoria> porPeriodo(LocalDateTime inicio, LocalDateTime fim) {
		return repository.findByDataHoraBetweenOrderByDataHoraDesc(inicio, fim);
	}

	public List<EventoAuditoria> porAtorEPeriodo(Long atorId, LocalDateTime inicio, LocalDateTime fim) {
		return repository.findByAtorIdAndDataHoraBetweenOrderByDataHoraDesc(atorId, inicio, fim);
	}

	/**
	 * Auditoria paginada com os filtros da tela. Com tipo + id, mostra o histórico da entidade
	 * (sem limitar por período); caso contrário, o período informado.
	 */
	public Page<EventoAuditoria> paginar(String tipo, Long entidadeId, LocalDateTime inicio, LocalDateTime fim,
			String acao, String ator, int pagina, int tamanho) {
		Specification<EventoAuditoria> spec = (root, query, cb) -> {
			List<Predicate> p = new ArrayList<>();
			if (tipo != null && !tipo.isBlank() && entidadeId != null) {
				p.add(cb.equal(root.get("tipoEntidade"), tipo));
				p.add(cb.equal(root.get("entidadeId"), entidadeId));
			} else {
				p.add(cb.between(root.get("dataHora"), inicio, fim));
				if (tipo != null && !tipo.isBlank()) p.add(cb.equal(root.get("tipoEntidade"), tipo));
			}
			if (acao != null && !acao.isBlank()) p.add(cb.equal(root.get("acao"), AcaoAuditoria.valueOf(acao)));
			if (ator != null && !ator.isBlank()) p.add(cb.equal(root.get("atorNome"), ator));
			return cb.and(p.toArray(new Predicate[0]));
		};
		return repository.findAll(spec, PageRequest.of(Math.max(0, pagina - 1), Math.min(Math.max(tamanho, 1), 200),
				Sort.by(Sort.Direction.DESC, "dataHora")));
	}

	/** Valores possíveis dos filtros "ação" e "autor" (antes extraídos da lista baixada inteira). */
	public java.util.Map<String, List<String>> opcoes() {
		java.util.Map<String, List<String>> mapa = new java.util.LinkedHashMap<>();
		mapa.put("acoes", java.util.Arrays.stream(AcaoAuditoria.values()).map(Enum::name).sorted().toList());
		mapa.put("atores", repository.atoresDistintos());
		return mapa;
	}

	public List<EventoAuditoria> recentes(int limite) {
		return repository.findByOrderByDataHoraDesc(PageRequest.of(0, limite));
	}
}

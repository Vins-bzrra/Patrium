package com.vins.patrium.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.vins.patrium.dto.LocalizacaoDTO;
import com.vins.patrium.entity.AcaoAuditoria;
import com.vins.patrium.entity.Localizacao;
import com.vins.patrium.entity.StatusItem;
import com.vins.patrium.entity.UnidadeOrganizacional;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.repository.LocalizacaoRepository;
import com.vins.patrium.repository.UnidadeOrganizacionalRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class LocalizacaoService {

	private LocalizacaoRepository repository;
	private UnidadeOrganizacionalRepository unidadeRepository;
	private ItemRepository itemRepository;
	private AuditoriaService auditoriaService;

	public Localizacao criar(LocalizacaoDTO dto, Users ator) {
		Localizacao localizacao = new Localizacao();
		localizacao.setNome(dto.getNome());
		localizacao.setDescricao(dto.getDescricao());
		localizacao.setAtiva(true);

		if (dto.getUnidadeOrganizacionalId() != null) {
			UnidadeOrganizacional unidade = unidadeRepository.findById(dto.getUnidadeOrganizacionalId())
					.orElseThrow(() -> new RuntimeException("Unidade organizacional não encontrada"));
			localizacao.setUnidadeOrganizacional(unidade);
		}

		Localizacao salva = repository.save(localizacao);

		auditoriaService.registrar("Localizacao", salva.getId(), AcaoAuditoria.CRIACAO, ator, null,
				salva.getNome(), "Localização criada: " + salva.getNome());

		return salva;
	}

	public List<Localizacao> listarAtivas() {
		return repository.findByAtivaTrue();
	}

	public List<Localizacao> listarTodas(boolean incluirInativas) {
		return incluirInativas ? repository.findAll() : repository.findByAtivaTrue();
	}

	public Localizacao atualizar(Long id, LocalizacaoDTO dto, Users ator) {
		Localizacao localizacao = repository.findById(id)
				.orElseThrow(() -> new RuntimeException("Localização não encontrada"));

		localizacao.setNome(dto.getNome());
		localizacao.setDescricao(dto.getDescricao());

		if (dto.getUnidadeOrganizacionalId() != null) {
			UnidadeOrganizacional unidade = unidadeRepository.findById(dto.getUnidadeOrganizacionalId())
					.orElseThrow(() -> new RuntimeException("Unidade organizacional não encontrada"));
			localizacao.setUnidadeOrganizacional(unidade);
		} else {
			localizacao.setUnidadeOrganizacional(null);
		}

		Localizacao salva = repository.save(localizacao);

		auditoriaService.registrar("Localizacao", salva.getId(), AcaoAuditoria.ATUALIZACAO, ator, null, null,
				"Localização atualizada: " + salva.getNome());

		return salva;
	}

	public Localizacao reativar(Long id, Users ator) {
		Localizacao localizacao = repository.findById(id)
				.orElseThrow(() -> new RuntimeException("Localização não encontrada"));
		localizacao.setAtiva(true);
		Localizacao salva = repository.save(localizacao);

		auditoriaService.registrar("Localizacao", salva.getId(), AcaoAuditoria.ATUALIZACAO, ator,
				"INATIVA", "ATIVA", "Localização reativada: " + salva.getNome());

		return salva;
	}

	public void inativar(Long id, Users ator) {
		Localizacao localizacao = repository.findById(id)
				.orElseThrow(() -> new RuntimeException("Localização não encontrada"));

		if (itemRepository.existsByLocalizacaoIdAndStatusNot(id, StatusItem.BAIXADO)) {
			throw new RuntimeException("Não é possível inativar: existem itens ativos alocados nesta localização.");
		}

		localizacao.setAtiva(false);
		repository.save(localizacao);

		auditoriaService.registrar("Localizacao", localizacao.getId(), AcaoAuditoria.INATIVACAO, ator,
				"ATIVA", "INATIVA", "Localização inativada: " + localizacao.getNome());
	}
}

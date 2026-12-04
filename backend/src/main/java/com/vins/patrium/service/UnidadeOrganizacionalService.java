package com.vins.patrium.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.vins.patrium.dto.UnidadeOrganizacionalDTO;
import com.vins.patrium.entity.AcaoAuditoria;
import com.vins.patrium.entity.StatusItem;
import com.vins.patrium.entity.TipoUnidadeOrganizacional;
import com.vins.patrium.entity.UnidadeOrganizacional;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.ItemRepository;
import com.vins.patrium.repository.UnidadeOrganizacionalRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class UnidadeOrganizacionalService {

	private UnidadeOrganizacionalRepository repository;
	private ItemRepository itemRepository;
	private AuditoriaService auditoriaService;

	public UnidadeOrganizacional criar(UnidadeOrganizacionalDTO dto, Users ator) {
		UnidadeOrganizacional unidade = new UnidadeOrganizacional();
		unidade.setNome(dto.getNome());
		unidade.setCodigo(dto.getCodigo());
		unidade.setTipo(TipoUnidadeOrganizacional.valueOf(dto.getTipo()));
		unidade.setDescricao(dto.getDescricao());
		unidade.setAtiva(true);

		if (dto.getUnidadePaiId() != null) {
			UnidadeOrganizacional unidadePai = repository.findById(dto.getUnidadePaiId())
					.orElseThrow(() -> new RuntimeException("Unidade pai não encontrada"));
			unidade.setUnidadePai(unidadePai);
		}

		UnidadeOrganizacional salva = repository.save(unidade);

		auditoriaService.registrar("UnidadeOrganizacional", salva.getId(), AcaoAuditoria.CRIACAO, ator, null,
				salva.getNome(), "Unidade organizacional criada: " + salva.getNome());

		return salva;
	}

	public List<UnidadeOrganizacional> listarRaizes() {
		return repository.findByUnidadePaiIsNullAndAtivaTrue();
	}

	public List<UnidadeOrganizacional> listarSubunidades(Long unidadePaiId) {
		return repository.findByUnidadePaiIdAndAtivaTrue(unidadePaiId);
	}

	public List<UnidadeOrganizacional> listarTodas(boolean incluirInativas) {
		return incluirInativas ? repository.findAll() : repository.findByAtivaTrue();
	}

	public UnidadeOrganizacional buscarPorId(Long id) {
		return repository.findById(id).orElseThrow(() -> new RuntimeException("Unidade organizacional não encontrada"));
	}

	public UnidadeOrganizacional atualizar(Long id, UnidadeOrganizacionalDTO dto, Users ator) {
		UnidadeOrganizacional unidade = repository.findById(id)
				.orElseThrow(() -> new RuntimeException("Unidade organizacional não encontrada"));

		unidade.setNome(dto.getNome());
		unidade.setCodigo(dto.getCodigo());
		unidade.setTipo(TipoUnidadeOrganizacional.valueOf(dto.getTipo()));
		unidade.setDescricao(dto.getDescricao());

		if (dto.getUnidadePaiId() != null) {
			if (dto.getUnidadePaiId().equals(id)) {
				throw new RuntimeException("Uma unidade não pode ser pai de si mesma");
			}
			UnidadeOrganizacional unidadePai = repository.findById(dto.getUnidadePaiId())
					.orElseThrow(() -> new RuntimeException("Unidade pai não encontrada"));
			unidade.setUnidadePai(unidadePai);
		} else {
			unidade.setUnidadePai(null);
		}

		UnidadeOrganizacional salva = repository.save(unidade);

		auditoriaService.registrar("UnidadeOrganizacional", salva.getId(), AcaoAuditoria.ATUALIZACAO, ator, null,
				null, "Unidade organizacional atualizada: " + salva.getNome());

		return salva;
	}

	public UnidadeOrganizacional reativar(Long id, Users ator) {
		UnidadeOrganizacional unidade = repository.findById(id)
				.orElseThrow(() -> new RuntimeException("Unidade organizacional não encontrada"));
		unidade.setAtiva(true);
		unidade.setDataInativacao(null);
		UnidadeOrganizacional salva = repository.save(unidade);

		auditoriaService.registrar("UnidadeOrganizacional", salva.getId(), AcaoAuditoria.ATUALIZACAO, ator,
				"INATIVA", "ATIVA", "Unidade organizacional reativada: " + salva.getNome());

		return salva;
	}

	/**
	 * Baixa lógica da unidade: nunca é excluída fisicamente. Bloqueia a inativação se existirem
	 * itens ativos vinculados ou subunidades ainda ativas, preservando a integridade histórica.
	 */
	public void inativar(Long id, Users ator) {
		UnidadeOrganizacional unidade = repository.findById(id)
				.orElseThrow(() -> new RuntimeException("Unidade organizacional não encontrada"));

		if (repository.existsByUnidadePaiIdAndAtivaTrue(id)) {
			throw new RuntimeException("Não é possível inativar: existem subunidades ativas vinculadas.");
		}

		if (itemRepository.existsByUnidadeResponsavelIdAndStatusNot(id, StatusItem.BAIXADO)) {
			throw new RuntimeException("Não é possível inativar: existem itens ativos vinculados a esta unidade.");
		}

		unidade.setAtiva(false);
		unidade.setDataInativacao(LocalDateTime.now());
		repository.save(unidade);

		auditoriaService.registrar("UnidadeOrganizacional", unidade.getId(), AcaoAuditoria.INATIVACAO, ator,
				"ATIVA", "INATIVA", "Unidade organizacional inativada: " + unidade.getNome());
	}
}

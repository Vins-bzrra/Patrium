package com.vins.patrium.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.vins.patrium.dto.CategoriaItemDTO;
import com.vins.patrium.entity.AcaoAuditoria;
import com.vins.patrium.entity.CategoriaItem;
import com.vins.patrium.entity.Users;
import com.vins.patrium.repository.CategoriaItemRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class CategoriaItemService {

	private CategoriaItemRepository repository;
	private AuditoriaService auditoriaService;

	public CategoriaItem criar(CategoriaItemDTO dto, Users ator) {
		if (repository.findByNomeIgnoreCase(dto.getNome()).isPresent()) {
			throw new RuntimeException("Já existe uma categoria com esse nome.");
		}

		CategoriaItem categoria = new CategoriaItem();
		categoria.setNome(dto.getNome());
		categoria.setAtiva(true);

		if (dto.getCategoriaPaiId() != null) {
			CategoriaItem categoriaPai = repository.findById(dto.getCategoriaPaiId())
					.orElseThrow(() -> new RuntimeException("Categoria pai não encontrada"));
			categoria.setCategoriaPai(categoriaPai);
		}

		CategoriaItem salva = repository.save(categoria);

		auditoriaService.registrar("CategoriaItem", salva.getId(), AcaoAuditoria.CRIACAO, ator, null,
				salva.getNome(), "Categoria de item criada: " + salva.getNome());

		return salva;
	}

	public List<CategoriaItem> listarAtivas() {
		return repository.findByAtivaTrue();
	}

	public List<CategoriaItem> listarTodas(boolean incluirInativas) {
		return incluirInativas ? repository.findAll() : repository.findByAtivaTrue();
	}

	public CategoriaItem atualizar(Long id, CategoriaItemDTO dto, Users ator) {
		CategoriaItem categoria = repository.findById(id)
				.orElseThrow(() -> new RuntimeException("Categoria não encontrada"));

		if (repository.findByNomeIgnoreCaseAndIdNot(dto.getNome(), id).isPresent()) {
			throw new RuntimeException("Já existe uma categoria com esse nome.");
		}

		categoria.setNome(dto.getNome());
		if (dto.getCategoriaPaiId() != null) {
			CategoriaItem categoriaPai = repository.findById(dto.getCategoriaPaiId())
					.orElseThrow(() -> new RuntimeException("Categoria pai não encontrada"));
			categoria.setCategoriaPai(categoriaPai);
		} else {
			categoria.setCategoriaPai(null);
		}

		CategoriaItem salva = repository.save(categoria);

		auditoriaService.registrar("CategoriaItem", salva.getId(), AcaoAuditoria.ATUALIZACAO, ator, null, null,
				"Categoria de item atualizada: " + salva.getNome());

		return salva;
	}

	public void inativar(Long id, Users ator) {
		CategoriaItem categoria = repository.findById(id)
				.orElseThrow(() -> new RuntimeException("Categoria não encontrada"));
		categoria.setAtiva(false);
		repository.save(categoria);

		auditoriaService.registrar("CategoriaItem", categoria.getId(), AcaoAuditoria.INATIVACAO, ator,
				"ATIVA", "INATIVA", "Categoria de item inativada: " + categoria.getNome());
	}

	public CategoriaItem reativar(Long id, Users ator) {
		CategoriaItem categoria = repository.findById(id)
				.orElseThrow(() -> new RuntimeException("Categoria não encontrada"));
		categoria.setAtiva(true);
		CategoriaItem salva = repository.save(categoria);

		auditoriaService.registrar("CategoriaItem", salva.getId(), AcaoAuditoria.ATUALIZACAO, ator,
				"INATIVA", "ATIVA", "Categoria de item reativada: " + salva.getNome());

		return salva;
	}
}

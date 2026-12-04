package com.vins.patrium.dto.resposta;

import com.vins.patrium.entity.CategoriaItem;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CategoriaItemRespostaDTO {

	private Long id;
	private String nome;
	private Long categoriaPaiId;
	private boolean ativo;

	public static CategoriaItemRespostaDTO de(CategoriaItem categoria) {
		Long categoriaPaiId = categoria.getCategoriaPai() != null ? categoria.getCategoriaPai().getId() : null;
		return new CategoriaItemRespostaDTO(categoria.getId(), categoria.getNome(), categoriaPaiId,
				Boolean.TRUE.equals(categoria.getAtiva()));
	}
}

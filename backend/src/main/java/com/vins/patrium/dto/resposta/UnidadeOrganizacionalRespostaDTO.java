package com.vins.patrium.dto.resposta;

import com.vins.patrium.entity.UnidadeOrganizacional;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UnidadeOrganizacionalRespostaDTO {

	private Long id;
	private String nome;
	private String codigo;
	private String tipo;
	private String descricao;
	private Long unidadePaiId;
	private boolean ativo;

	public static UnidadeOrganizacionalRespostaDTO de(UnidadeOrganizacional unidade) {
		Long unidadePaiId = unidade.getUnidadePai() != null ? unidade.getUnidadePai().getId() : null;
		return new UnidadeOrganizacionalRespostaDTO(unidade.getId(), unidade.getNome(), unidade.getCodigo(),
				unidade.getTipo().name(), unidade.getDescricao(), unidadePaiId, Boolean.TRUE.equals(unidade.getAtiva()));
	}
}

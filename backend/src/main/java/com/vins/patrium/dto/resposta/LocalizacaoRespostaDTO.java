package com.vins.patrium.dto.resposta;

import com.vins.patrium.entity.Localizacao;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LocalizacaoRespostaDTO {

	private Long id;
	private String nome;
	private String descricao;
	private Long unidadeOrganizacionalId;
	private boolean ativo;

	public static LocalizacaoRespostaDTO de(Localizacao localizacao) {
		Long unidadeId = localizacao.getUnidadeOrganizacional() != null ? localizacao.getUnidadeOrganizacional().getId() : null;
		return new LocalizacaoRespostaDTO(localizacao.getId(), localizacao.getNome(), localizacao.getDescricao(),
				unidadeId, Boolean.TRUE.equals(localizacao.getAtiva()));
	}
}

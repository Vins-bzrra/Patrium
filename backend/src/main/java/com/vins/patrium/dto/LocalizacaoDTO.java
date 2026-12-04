package com.vins.patrium.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class LocalizacaoDTO {

	private String nome;
	private String descricao;
	private Long unidadeOrganizacionalId;

}

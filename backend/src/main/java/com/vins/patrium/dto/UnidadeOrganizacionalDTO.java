package com.vins.patrium.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UnidadeOrganizacionalDTO {

	private String nome;
	private String codigo;
	private String tipo;
	private String descricao;
	private Long unidadePaiId;

}

package com.vins.patrium.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ChamadoCreateDTO {

	private String titulo;
	private String descricao;
	private String prioridade;
	private String categoria;
	private Long itemId;
	/** Chamado de substituição pode pedir a troca de mais de um bem. */
	private List<Long> itemIds;
	private Long unidadeId;

}

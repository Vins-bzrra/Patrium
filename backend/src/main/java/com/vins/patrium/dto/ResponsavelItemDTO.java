package com.vins.patrium.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ResponsavelItemDTO {

	/** Quem fica com o item; vazio/nulo devolve o item à unidade. */
	private String texto;

	/** ATRIBUICAO, EMPRESTIMO ou DEVOLUCAO. Opcional: sem ele, texto vazio = devolução, preenchido = atribuição. */
	private String tipo;
}

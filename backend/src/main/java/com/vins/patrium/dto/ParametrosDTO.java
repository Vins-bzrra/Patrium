package com.vins.patrium.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ParametrosDTO {

	/** Nome que assina eletronicamente o termo de transferência. */
	private String empresaNome;
	/** Tamanho máximo de cada arquivo enviado como termo de transferência. */
	private Integer uploadTamanhoMaxMb;
	/** Quantidade máxima de imagens por envio de termo. */
	private Integer uploadMaxImagens;
	/** Prazo padrão de devolução de itens emprestados. */
	private Integer emprestimoPrazoDias;
}

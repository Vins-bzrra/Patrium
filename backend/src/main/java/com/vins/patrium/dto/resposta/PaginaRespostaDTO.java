package com.vins.patrium.dto.resposta;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PaginaRespostaDTO<T> {

	private List<T> conteudo;
	/** Página atual, começando em 1 (como na interface). */
	private int pagina;
	private int tamanho;
	/** Total de registros que atendem aos filtros. */
	private long total;
	private int totalPaginas;
	/** Total de registros sem filtros (para o "X de Y" da interface). */
	private long totalGeral;
}

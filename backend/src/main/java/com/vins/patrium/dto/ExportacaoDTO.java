package com.vins.patrium.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Tabela já calculada pelo frontend (mesmas colunas/linhas do CSV) para ser renderizada em Excel ou PDF. */
@Getter
@Setter
@NoArgsConstructor
public class ExportacaoDTO {

	private String titulo;
	private String subtitulo;
	private List<String> colunas;
	private List<List<Object>> linhas;
}

package com.vins.patrium.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ItemDTO {

	private Long id;
	private String marca;
	private String modelo;
	private String patrimonio;
	private LocalDate dataAquisicao;
	private String fornecedor;
	private BigDecimal valorAquisicao;
	private Long unidadeResponsavelId;
	private Long localizacaoId;
	private String status;
	private String condicao;
	private Long categoriaId;
	private String numeroSerie;
	private String descricao;

}

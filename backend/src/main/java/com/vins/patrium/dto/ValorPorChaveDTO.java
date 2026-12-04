package com.vins.patrium.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ValorPorChaveDTO {

	private String chave;
	private BigDecimal valorTotal;

}

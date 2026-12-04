package com.vins.patrium.dto;

import com.vins.patrium.entity.StatusItem;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Um par de substituição: o item que entra no setor e o item que sai dele. O item que sai vai
 * para o destino informado aqui (depósito, manutenção...), com o status que recebe ao chegar.
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ParSubstituicaoDTO {

	private Long entraItemId;
	private Long saiItemId;
	private Long saiUnidadeDestinoId;
	private Long saiLocalizacaoDestinoId;
	private StatusItem saiStatusFinal;

}

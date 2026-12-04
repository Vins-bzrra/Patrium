package com.vins.patrium.dto.resposta;

import com.vins.patrium.entity.ItemChange;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AlteracaoItemRespostaDTO {

	private Long id;
	private String atributo;
	private String valorAnterior;
	private String valorNovo;
	private String usuarioNome;
	private String usuarioMatricula;
	private String dataHora;

	public static AlteracaoItemRespostaDTO de(ItemChange c) {
		return new AlteracaoItemRespostaDTO(c.getId(), c.getAttributeName(), c.getOldValue(), c.getNewValue(),
				c.getUserName(), c.getUserRegistration(), c.getChangeDateTime() != null ? c.getChangeDateTime().toString() : null);
	}
}

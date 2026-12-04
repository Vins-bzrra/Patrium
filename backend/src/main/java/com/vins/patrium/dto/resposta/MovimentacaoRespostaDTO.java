package com.vins.patrium.dto.resposta;

import com.vins.patrium.entity.ItemMovementHistory;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class MovimentacaoRespostaDTO {

	private Long id;
	private String tipo;
	private String origem;
	private String localizacaoOrigem;
	private String destino;
	private String localizacaoDestino;
	private String usuarioNome;
	private String usuarioMatricula;
	private String dataHora;

	public static MovimentacaoRespostaDTO de(ItemMovementHistory h) {
		return new MovimentacaoRespostaDTO(h.getId(), h.getMovementType(), h.getPreviousOwner(),
				h.getPreviousUnitLocation(), h.getNewOwner(), h.getNewUnitLocation(), h.getNameUser(),
				h.getRegistrationUser(), h.getMovementDateTime() != null ? h.getMovementDateTime().toString() : null);
	}
}

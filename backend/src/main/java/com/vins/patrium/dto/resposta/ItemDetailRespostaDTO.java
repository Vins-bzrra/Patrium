package com.vins.patrium.dto.resposta;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ItemDetailRespostaDTO {

	private ItemRespostaDTO item;
	private List<MovimentacaoRespostaDTO> history;
}

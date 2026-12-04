package com.vins.patrium.dto.resposta;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Transferência aberta a partir de um chamado. O termo só aparece no chamado depois do
 * recebimento, quando já está assinado.
 */
@Getter
@AllArgsConstructor
public class TransferenciaVinculadaRespostaDTO {

	private Long id;
	private String status;
	private DocumentoTransferenciaRespostaDTO documento;
}

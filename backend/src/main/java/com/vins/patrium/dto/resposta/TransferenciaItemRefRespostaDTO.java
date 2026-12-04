package com.vins.patrium.dto.resposta;

import com.vins.patrium.entity.ItemTransferencia;

import lombok.Getter;
import lombok.AllArgsConstructor;

@Getter
@AllArgsConstructor
public class TransferenciaItemRefRespostaDTO {

	private Long itemId;
	private String patrimonio;
	private String descricao;
	private String marca;
	private String modelo;
	private Long unidadeOrigemId;
	private String unidadeOrigemNome;
	private String localizacaoOrigemNome;
	/** MOVIMENTADO, ENTREGUE ou RECOLHIDO. */
	private String papel;
	private String unidadeDestinoNome;
	private String localizacaoDestinoNome;
	/** Patrimônio do item que este (ENTREGUE) substitui. */
	private String substituiPatrimonio;

	public static TransferenciaItemRefRespostaDTO de(ItemTransferencia it) {
		return new TransferenciaItemRefRespostaDTO(
				it.getItem().getId(),
				it.getItem().getPatrimonio(),
				it.getItem().getDescricao(),
				it.getItem().getMarca(),
				it.getItem().getModelo(),
				it.getUnidadeOrigem() != null ? it.getUnidadeOrigem().getId() : null,
				it.getUnidadeOrigem() != null ? it.getUnidadeOrigem().getNome() : null,
				it.getLocalizacaoOrigem() != null ? it.getLocalizacaoOrigem().getNome() : null,
				it.getPapel().name(),
				it.getUnidadeDestino() != null ? it.getUnidadeDestino().getNome() : null,
				it.getLocalizacaoDestino() != null ? it.getLocalizacaoDestino().getNome() : null,
				it.getSubstitui() != null ? it.getSubstitui().getItem().getPatrimonio() : null);
	}
}

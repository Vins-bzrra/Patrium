package com.vins.patrium.dto;

import java.util.List;

import com.vins.patrium.entity.TipoTransferencia;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TransferenciaCreateDTO {

	private List<Long> itemIds;
	private Long unidadeDestinoId;
	private Long localizacaoDestinoId;
	private String motivo;
	private String observacao;
	private Long chamadoId;
	/** Opcional: quando omitido, é inferido (SUBSTITUICAO se houver pares, senão INTERNA ou ENTRE_UNIDADES). */
	private TipoTransferencia tipo;
	/** Só para SUBSTITUICAO: pares de itens que entram e saem do setor. */
	private List<ParSubstituicaoDTO> substituicoes;

}

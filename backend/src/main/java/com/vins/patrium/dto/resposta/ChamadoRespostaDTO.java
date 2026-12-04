package com.vins.patrium.dto.resposta;

import java.util.List;

import com.vins.patrium.entity.Chamado;
import com.vins.patrium.entity.Item;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ChamadoRespostaDTO {

	private Long id;
	private String titulo;
	private String descricao;
	private String prioridade;
	private String categoria;
	private String status;
	private Long itemId;
	private String itemPatrimonio;
	private String itemDescricao;
	private String itemMarca;
	private String itemModelo;
	private Long unidadeId;
	private String unidadeNome;
	private Long solicitanteId;
	private String solicitanteNome;
	private Long responsavelId;
	private String responsavelNome;
	private String solucao;
	private String motivoEncerramento;
	private String criadoEm;
	private String atualizadoEm;
	private List<TransferenciaVinculadaRespostaDTO> transferencias;
	/** Patrimônios dos bens pedidos para substituição (chamado de substituição). */
	private List<String> itensSubstituicao;

	public static ChamadoRespostaDTO de(Chamado c, List<TransferenciaVinculadaRespostaDTO> transferencias) {
		return new ChamadoRespostaDTO(
				c.getId(),
				c.getTitulo(),
				c.getDescricao(),
				c.getPrioridade() != null ? c.getPrioridade().name() : null,
				c.getCategoria() != null ? c.getCategoria().name() : null,
				c.getStatus() != null ? c.getStatus().name() : null,
				c.getItem() != null ? c.getItem().getId() : null,
				c.getItem() != null ? c.getItem().getPatrimonio() : null,
				c.getItem() != null ? c.getItem().getDescricao() : null,
				c.getItem() != null ? c.getItem().getMarca() : null,
				c.getItem() != null ? c.getItem().getModelo() : null,
				c.getUnidade() != null ? c.getUnidade().getId() : null,
				c.getUnidade() != null ? c.getUnidade().getNome() : null,
				c.getSolicitante() != null ? c.getSolicitante().getId() : null,
				c.getSolicitante() != null ? c.getSolicitante().getName() + " " + c.getSolicitante().getLastName() : null,
				c.getResponsavel() != null ? c.getResponsavel().getId() : null,
				c.getResponsavel() != null ? c.getResponsavel().getName() + " " + c.getResponsavel().getLastName() : null,
				c.getSolucao(),
				c.getMotivoEncerramento(),
				c.getDataAbertura() != null ? c.getDataAbertura().toString() : null,
				(c.getDataFechamento() != null ? c.getDataFechamento() : c.getDataAbertura()) != null
						? (c.getDataFechamento() != null ? c.getDataFechamento() : c.getDataAbertura()).toString()
						: null,
				transferencias,
				c.getItensSubstituicao().stream().map(Item::getPatrimonio).toList());
	}
}

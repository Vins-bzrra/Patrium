package com.vins.patrium.dto.resposta;

import java.time.LocalDateTime;
import java.util.List;

import com.vins.patrium.entity.ParteTermo;
import com.vins.patrium.entity.Transferencia;
import com.vins.patrium.entity.Users;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TransferenciaRespostaDTO {

	private Long id;
	private List<TransferenciaItemRefRespostaDTO> itens;
	private Long unidadeDestinoId;
	private String unidadeDestinoNome;
	private Long localizacaoDestinoId;
	private String localizacaoDestinoNome;
	private String tipo;
	private String status;
	private Long solicitanteId;
	private String solicitanteNome;
	private Long responsavelId;
	private String responsavelNome;
	private String motivo;
	private String observacao;
	private String motivoCancelamento;
	private String criadoEm;
	private String atualizadoEm;
	/** Termo do recebimento dos itens (compatibilidade com telas que mostram um termo só). */
	private DocumentoTransferenciaRespostaDTO documento;
	/** Todos os termos da transferência, um por parte exigida pelo tipo. */
	private List<DocumentoTransferenciaRespostaDTO> termos;
	private Long chamadoId;

	public static DocumentoTransferenciaRespostaDTO documentoDeRecebimento(List<DocumentoTransferenciaRespostaDTO> termos) {
		return termos.stream().filter(d -> ParteTermo.RECEBEDOR_ENTREGA.name().equals(d.getParte())).findFirst().orElse(null);
	}

	public static TransferenciaRespostaDTO de(Transferencia t, List<DocumentoTransferenciaRespostaDTO> termos, Long chamadoId) {
		Users responsavel = t.getResponsavelRecebimento() != null ? t.getResponsavelRecebimento()
				: t.getResponsavelAprovacao();

		LocalDateTime atualizadoEm = t.getDataCancelamento() != null ? t.getDataCancelamento()
				: t.getDataRecebimento() != null ? t.getDataRecebimento()
				: t.getDataEnvio() != null ? t.getDataEnvio()
				: t.getDataAprovacao() != null ? t.getDataAprovacao()
				: t.getDataSolicitacao();

		return new TransferenciaRespostaDTO(
				t.getId(),
				t.getItens().stream().map(TransferenciaItemRefRespostaDTO::de).toList(),
				t.getUnidadeDestino() != null ? t.getUnidadeDestino().getId() : null,
				t.getUnidadeDestino() != null ? t.getUnidadeDestino().getNome() : null,
				t.getLocalizacaoDestino() != null ? t.getLocalizacaoDestino().getId() : null,
				t.getLocalizacaoDestino() != null ? t.getLocalizacaoDestino().getNome() : null,
				t.getTipo() != null ? t.getTipo().name() : null,
				t.getStatus().name(),
				t.getSolicitante() != null ? t.getSolicitante().getId() : null,
				t.getSolicitante() != null ? t.getSolicitante().getName() + " " + t.getSolicitante().getLastName() : null,
				responsavel != null ? responsavel.getId() : null,
				responsavel != null ? responsavel.getName() + " " + responsavel.getLastName() : null,
				t.getMotivo(),
				t.getObservacao(),
				t.getMotivoCancelamento(),
				t.getDataSolicitacao() != null ? t.getDataSolicitacao().toString() : null,
				atualizadoEm != null ? atualizadoEm.toString() : null,
				documentoDeRecebimento(termos),
				termos,
				chamadoId);
	}
}

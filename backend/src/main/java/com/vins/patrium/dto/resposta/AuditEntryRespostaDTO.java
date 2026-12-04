package com.vins.patrium.dto.resposta;

import com.vins.patrium.entity.EventoAuditoria;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuditEntryRespostaDTO {

	private Long id;
	private Long atorId;
	private String atorNome;
	private String atorMatricula;
	private String timestamp;
	private String tipoEntidade;
	private Long entidadeId;
	private String acao;
	private String descricao;
	private String valorAnterior;
	private String valorNovo;
	/** Para eventos de Item: patrimônio, usado pelo frontend na rota /inventario/{patrimonio}. */
	private String itemPatrimonio;

	public static AuditEntryRespostaDTO de(EventoAuditoria e) {
		return de(e, null);
	}

	public static AuditEntryRespostaDTO de(EventoAuditoria e, String itemPatrimonio) {
		return new AuditEntryRespostaDTO(
				e.getId(),
				e.getAtor() != null ? e.getAtor().getId() : null,
				e.getAtorNome(),
				e.getAtorMatricula(),
				e.getDataHora() != null ? e.getDataHora().toString() : null,
				e.getTipoEntidade(),
				e.getEntidadeId(),
				e.getAcao() != null ? e.getAcao().name() : null,
				e.getDescricao(),
				e.getValorAnterior(),
				e.getValorNovo(),
				itemPatrimonio);
	}
}

package com.vins.patrium.dto.resposta;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class NotificacaoRespostaDTO {

	/** Chave estável (ex.: "chamado-sem-responsavel-12"), útil para o frontend controlar o que já foi visto. */
	private String id;
	/** neutral | info | warning | error */
	private String variante;
	private String titulo;
	private String descricao;
	/** Rota do frontend para onde a notificação leva. */
	private String link;
	private String dataHora;
}

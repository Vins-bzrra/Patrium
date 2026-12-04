package com.vins.patrium.dto.resposta;

import com.vins.patrium.entity.ComentarioChamado;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ComentarioChamadoRespostaDTO {

	private Long id;
	private Long autorId;
	private String autorNome;
	private String texto;
	private String tipo;
	private String dataHora;

	public static ComentarioChamadoRespostaDTO de(ComentarioChamado c) {
		return new ComentarioChamadoRespostaDTO(
				c.getId(),
				c.getAutor() != null ? c.getAutor().getId() : null,
				c.getAutor() != null ? c.getAutor().getName() + " " + c.getAutor().getLastName() : null,
				c.getTexto(),
				c.getTipo().name(),
				c.getDataHora() != null ? c.getDataHora().toString() : null);
	}
}

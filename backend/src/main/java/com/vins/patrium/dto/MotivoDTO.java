package com.vins.patrium.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO genérico para operações que só precisam de um texto de motivo/solução
 * (resolver, fechar, reabrir, cancelar chamado).
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class MotivoDTO {

	private String texto;

}

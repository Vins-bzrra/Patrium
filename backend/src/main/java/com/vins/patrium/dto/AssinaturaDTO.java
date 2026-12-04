package com.vins.patrium.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AssinaturaDTO {

	/**
	 * Credenciais de quem está fisicamente recebendo os itens — não necessariamente quem está
	 * logado no sistema. São reautenticadas aqui para que a assinatura não possa ser aplicada em
	 * nome de outra pessoa pelo operador que está com a tela aberta. Vazias quando quem está
	 * logado é o próprio cliente externo (usuário USER) assinando em nome dele mesmo.
	 */
	private String matricula;
	private String senha;
}

package com.vins.patrium.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class ParteTermoTest {

	@Test
	void substituicaoExigeOsDoisTermos() {
		assertThat(ParteTermo.exigidasPara(TipoTransferencia.SUBSTITUICAO))
				.containsExactly(ParteTermo.RECEBEDOR_ENTREGA, ParteTermo.RECEBEDOR_RECOLHIMENTO);
	}

	@Test
	void tiposSimplesExigemSoOTermoDeRecebimento() {
		for (TipoTransferencia tipo : List.of(TipoTransferencia.ENTRE_UNIDADES, TipoTransferencia.ENTREGA,
				TipoTransferencia.RECOLHIMENTO, TipoTransferencia.MANUTENCAO_ENVIO, TipoTransferencia.MANUTENCAO_RETORNO)) {
			assertThat(ParteTermo.exigidasPara(tipo)).as(tipo.name()).containsExactly(ParteTermo.RECEBEDOR_ENTREGA);
		}
	}
}

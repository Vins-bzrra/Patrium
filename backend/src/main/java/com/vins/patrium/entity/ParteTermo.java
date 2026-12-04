package com.vins.patrium.entity;

import java.util.List;

/** Quem recebe os itens e, portanto, quem assina o termo correspondente. */
public enum ParteTermo {
    /** Setor que recebe os itens entregues ou movimentados. */
    RECEBEDOR_ENTREGA,
    /** Depósito, patrimônio ou manutenção que recebe os itens recolhidos. */
    RECEBEDOR_RECOLHIMENTO;

    /** Termos que uma transferência do tipo precisa ter antes de ser recebida. */
    public static List<ParteTermo> exigidasPara(TipoTransferencia tipo) {
        return tipo == TipoTransferencia.SUBSTITUICAO
                ? List.of(RECEBEDOR_ENTREGA, RECEBEDOR_RECOLHIMENTO)
                : List.of(RECEBEDOR_ENTREGA);
    }
}

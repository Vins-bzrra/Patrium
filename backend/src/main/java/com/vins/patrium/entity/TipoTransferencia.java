package com.vins.patrium.entity;

/** Define as regras da transferência: aprovação, quem assina os termos e o destino dos itens. */
public enum TipoTransferencia {
    /** Muda a localização dentro da mesma unidade. */
    INTERNA,
    /** Muda a unidade responsável pelo patrimônio. */
    ENTRE_UNIDADES,
    /** Do depósito/almoxarifado para um setor. */
    ENTREGA,
    /** Do setor de volta para o depósito. */
    RECOLHIMENTO,
    MANUTENCAO_ENVIO,
    MANUTENCAO_RETORNO,
    /** Troca de bens: itens que entram no setor e itens que saem, pareados. */
    SUBSTITUICAO
}

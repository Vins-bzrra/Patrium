package com.vins.patrium.entity;

/**
 * Genérico o suficiente para cobrir tanto a estrutura interna da empresa proprietária
 * (departamentos, filiais, depósitos) quanto a estrutura interna de quem aluga equipamentos
 * (ex.: Prefeitura como TENANT raiz, com Secretarias/Subsecretarias como DEPARTAMENTO_INTERNO
 * abaixo dela na mesma árvore).
 */
public enum TipoUnidadeOrganizacional {
    DEPARTAMENTO_INTERNO,
    FILIAL,
    LOCATARIO,
    DEPOSITO,
    OUTRO
}

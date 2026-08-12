package com.clinicaestoque.entity.enums;

public enum StatusLote {
    ATIVO,
    ESGOTADO,
    VENCIDO,

    /**
     * Valor encontrado em dados legados/importados manualmente para o banco
     * (nenhum codigo atual grava esse valor; so ATIVO/ESGOTADO/VENCIDO sao
     * gravados pela API). Mantido aqui apenas para que o Hibernate consiga
     * ler registros antigos sem quebrar com IllegalArgumentException.
     * Tratado nos filtros do sistema como equivalente a ATIVO (disponivel).
     */
    DISPONIVEL
}

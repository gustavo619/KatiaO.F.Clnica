package com.clinicaestoque.dto.relatorio;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record ItemRelatorioDTO(
        String produtoNome,
        long quantidadeVendida,
        BigDecimal valorFaturado,
        BigDecimal custoTotal,
        BigDecimal lucro,
        BigDecimal margemPercentual
) {}

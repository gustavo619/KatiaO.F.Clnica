package com.clinicaestoque.dto.dashboard;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record IndicadoresResponse(
        long totalProdutos,
        long produtosEstoqueBaixo,
        long entradasDoMes,
        BigDecimal valorTotalEstoque,
        long produtosVencidos,
        long produtosProximosDoVencimento,
        long produtosVencimento60Dias,
        long produtosVencimento90Dias,
        long totalPacientes,
        long consultasHoje,
        long consultasMes
) {}

package com.clinicaestoque.dto.relatorio;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Builder
public record RelatorioResponse(
        LocalDate periodoInicio,
        LocalDate periodoFim,
        long entradasPeriodo,
        long saidasPeriodo,
        BigDecimal valorInvestido,
        BigDecimal valorFaturado,
        BigDecimal lucroEstimado,
        DestaqueDTO produtoMaisVendido,
        DestaqueDTO produtoMenosVendido,
        DestaqueDTO produtoMaiorLucro,
        DestaqueDTO produtoMenorMargem,
        DestaqueDTO produtoParado,
        DestaqueDTO produtoPrejuizo,
        List<ItemRelatorioDTO> itens
) {}

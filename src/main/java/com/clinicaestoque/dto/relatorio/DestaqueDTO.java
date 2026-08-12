package com.clinicaestoque.dto.relatorio;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record DestaqueDTO(
        String produtoNome,
        Long quantidade,
        BigDecimal valor,
        String detalhe
) {}

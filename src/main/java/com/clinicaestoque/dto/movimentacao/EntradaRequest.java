package com.clinicaestoque.dto.movimentacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EntradaRequest(
        @NotNull Long produtoId,
        @NotNull @Positive Integer quantidade,
        @NotBlank String numeroLote,
        @NotNull LocalDate dataValidade,
        LocalDate dataFabricacao,
        @NotBlank String fabricante,
        String fornecedor,
        String registroAnvisa,
        @NotNull @PositiveOrZero BigDecimal valor,
        String motivo
) {}

package com.clinicaestoque.dto.produto;

import com.clinicaestoque.entity.enums.Categoria;
import com.clinicaestoque.entity.enums.UnidadeMedida;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record ProdutoRequest(
        @NotBlank String nome,
        @NotNull Categoria categoria,
        @NotNull UnidadeMedida unidadeMedida,
        @NotNull @PositiveOrZero Integer estoqueMinimo,
        @NotNull @PositiveOrZero BigDecimal valorUnitario
) {}

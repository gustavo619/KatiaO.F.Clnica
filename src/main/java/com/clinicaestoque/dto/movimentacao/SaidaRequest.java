package com.clinicaestoque.dto.movimentacao;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SaidaRequest(
        @NotNull Long produtoId,
        @NotNull @Positive Integer quantidade,
        Long pacienteId,
        String motivo
) {}

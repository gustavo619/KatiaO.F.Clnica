package com.clinicaestoque.dto.consulta;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record MaterialConsumidoRequest(@NotNull Long produtoId, @NotNull @Positive Integer quantidade) {}

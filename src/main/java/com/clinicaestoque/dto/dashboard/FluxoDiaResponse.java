package com.clinicaestoque.dto.dashboard;

import lombok.Builder;

import java.time.LocalDate;

@Builder
public record FluxoDiaResponse(LocalDate data, long entradas, long saidas) {}

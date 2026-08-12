package com.clinicaestoque.dto.dashboard;

import lombok.Builder;

@Builder
public record FluxoMesResponse(String mes, long entradas, long saidas) {}

package com.clinicaestoque.dto.dashboard;

import lombok.Builder;

@Builder
public record VencimentoProximoResponse(String produtoNome, String numeroLote, long diasRestantes) {}

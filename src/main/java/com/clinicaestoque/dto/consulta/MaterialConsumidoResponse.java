package com.clinicaestoque.dto.consulta;

import lombok.Builder;

@Builder
public record MaterialConsumidoResponse(String produtoNome, Integer quantidade) {}

package com.clinicaestoque.dto.dashboard;

import lombok.Builder;

@Builder
public record ProdutoRankingResponse(String produtoNome, long quantidadeVendida) {}

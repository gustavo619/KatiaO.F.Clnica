package com.clinicaestoque.dto.lote;

import com.clinicaestoque.entity.enums.StatusLote;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Builder
public record LoteResponse(
        Long id,
        String produtoNome,
        String numeroLote,
        String fabricante,
        String fornecedor,
        String registroAnvisa,
        Integer quantidadeAtual,
        LocalDate dataFabricacao,
        LocalDate dataValidade,
        BigDecimal precoCompra,
        StatusLote status
) {}

package com.clinicaestoque.dto.movimentacao;

import com.clinicaestoque.entity.enums.TipoMovimentacao;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Builder
public record MovimentacaoResponse(
        Long id,
        TipoMovimentacao tipo,
        String produtoNome,
        Integer quantidade,
        String usuarioNome,
        String pacienteNome,
        BigDecimal valor,
        String motivo,
        LocalDateTime dataMovimentacao
) {}

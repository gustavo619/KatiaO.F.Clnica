package com.clinicaestoque.dto.dashboard;

import com.clinicaestoque.entity.enums.Categoria;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record CategoriaResumoResponse(Categoria categoria, BigDecimal valorTotal, long quantidadeTotal) {}

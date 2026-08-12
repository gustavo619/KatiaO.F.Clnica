package com.clinicaestoque.dto.produto;

import com.clinicaestoque.entity.enums.Categoria;
import com.clinicaestoque.entity.enums.StatusProduto;
import com.clinicaestoque.entity.enums.UnidadeMedida;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record ProdutoResponse(
        Long id,
        String nome,
        Categoria categoria,
        UnidadeMedida unidadeMedida,
        Integer estoqueMinimo,
        BigDecimal valorUnitario,
        Integer quantidadeAtual,
        StatusProduto status,
        Boolean ativo
) {}

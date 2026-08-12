package com.clinicaestoque.repository;

import com.clinicaestoque.entity.Movimentacao;
import com.clinicaestoque.entity.enums.TipoMovimentacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, Long> {

    @Query("""
        select m from Movimentacao m
        where (:produtoId is null or m.produto.id = :produtoId)
        and (:tipo is null or m.tipo = :tipo)
        and (:inicio is null or m.dataMovimentacao >= :inicio)
        and (:fim is null or m.dataMovimentacao <= :fim)
        order by m.dataMovimentacao desc
        """)
    List<Movimentacao> buscarComFiltros(@Param("produtoId") Long produtoId,
                                         @Param("tipo") TipoMovimentacao tipo,
                                         @Param("inicio") LocalDateTime inicio,
                                         @Param("fim") LocalDateTime fim);

    List<Movimentacao> findByTipoAndDataMovimentacaoBetween(TipoMovimentacao tipo, LocalDateTime inicio, LocalDateTime fim);

    List<Movimentacao> findByDataMovimentacaoBetween(LocalDateTime inicio, LocalDateTime fim);
}

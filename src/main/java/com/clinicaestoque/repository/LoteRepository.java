package com.clinicaestoque.repository;

import com.clinicaestoque.entity.Lote;
import com.clinicaestoque.entity.Produto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface LoteRepository extends JpaRepository<Lote, Long> {

    List<Lote> findAllByOrderByDataValidadeAsc();

    /** Lotes de um produto com saldo disponivel, mais proximos do vencimento primeiro (FIFO). */
    List<Lote> findByProdutoAndQuantidadeAtualGreaterThanOrderByDataValidadeAsc(Produto produto, Integer quantidade);

    List<Lote> findByProduto(Produto produto);

    List<Lote> findByDataValidadeBetween(LocalDate inicio, LocalDate fim);

    List<Lote> findByDataValidadeBefore(LocalDate data);
}

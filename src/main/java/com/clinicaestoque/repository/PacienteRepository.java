package com.clinicaestoque.repository;

import com.clinicaestoque.entity.Paciente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    @Query("""
        select p from Paciente p
        where (:busca is null or :busca = '' or lower(p.nome) like lower(concat('%', :busca, '%')) or p.cpf like concat('%', :busca, '%'))
        and (:ativo is null or p.ativo = :ativo)
        """)
    Page<Paciente> buscar(@Param("busca") String busca, @Param("ativo") Boolean ativo, Pageable pageable);

    java.util.List<Paciente> findByAtivoTrueOrderByNomeAsc();
}

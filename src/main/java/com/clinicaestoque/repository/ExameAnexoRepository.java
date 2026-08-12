package com.clinicaestoque.repository;

import com.clinicaestoque.entity.ExameAnexo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExameAnexoRepository extends JpaRepository<ExameAnexo, Long> {

    List<ExameAnexo> findByConsulta_IdOrderByDataCriacaoAsc(Long consultaId);

    /** Usado para validar que o anexo pertence mesmo a consulta informada na URL (evita acesso cruzado entre consultas). */
    Optional<ExameAnexo> findByIdAndConsulta_Id(Long id, Long consultaId);
}

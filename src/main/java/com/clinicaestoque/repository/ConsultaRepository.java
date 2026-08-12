package com.clinicaestoque.repository;

import com.clinicaestoque.entity.Consulta;
import com.clinicaestoque.entity.Paciente;
import com.clinicaestoque.entity.enums.StatusConsulta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {
    List<Consulta> findByPacienteOrderByDataConsultaDescHorarioDesc(Paciente paciente);
    List<Consulta> findByDataConsulta(LocalDate data);
    List<Consulta> findByDataConsultaBetween(LocalDate inicio, LocalDate fim);
    long countByDataConsulta(LocalDate data);

    /** Usado pela Agenda para bloquear duas consultas do mesmo profissional no mesmo horário (ex.: ao criar). */
    boolean existsByUsuario_IdAndDataConsultaAndHorarioAndStatusNot(
            Long usuarioId, LocalDate dataConsulta, LocalTime horario, StatusConsulta statusIgnorado);

    /** Mesma checagem, mas ignorando a própria consulta (usado ao editar/reagendar uma consulta já existente). */
    boolean existsByUsuario_IdAndDataConsultaAndHorarioAndStatusNotAndIdNot(
            Long usuarioId, LocalDate dataConsulta, LocalTime horario, StatusConsulta statusIgnorado, Long idIgnorado);
}

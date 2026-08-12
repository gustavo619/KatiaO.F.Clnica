package com.clinicaestoque.dto.consulta;

import com.clinicaestoque.entity.enums.StatusConsulta;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/** Reagendar (data/horario), mudar status (confirmar/cancelar) ou ajustar especialidade/tipo de uma consulta já existente. */
public record AgendaConsultaAtualizarRequest(
        @NotNull LocalDate dataConsulta,
        @NotNull LocalTime horario,
        @NotNull StatusConsulta status,
        String especialidade,
        String tipoAtendimento
) {}

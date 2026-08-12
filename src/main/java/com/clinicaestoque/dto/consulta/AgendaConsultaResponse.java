package com.clinicaestoque.dto.consulta;

import com.clinicaestoque.entity.enums.StatusConsulta;
import lombok.Builder;

import java.time.LocalDate;
import java.time.LocalTime;

/** Versao enxuta da consulta, usada só para desenhar a grade da Agenda (dia/semana/mês). */
@Builder
public record AgendaConsultaResponse(
        Long id,
        Long pacienteId,
        String pacienteNome,
        Long usuarioId,
        String medicoNome,
        LocalDate dataConsulta,
        LocalTime horario,
        String especialidade,
        String tipoAtendimento,
        StatusConsulta status
) {}

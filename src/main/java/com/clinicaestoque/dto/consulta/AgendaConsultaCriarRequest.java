package com.clinicaestoque.dto.consulta;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Criacao rapida de consulta direto pela Agenda (sem o formulario clinico
 * completo). O prontuario detalhado (queixa, prescricao, exames etc.)
 * continua sendo preenchido depois, pela tela de Historico Clinico do
 * paciente -- aqui so o essencial pra reservar o horario.
 */
public record AgendaConsultaCriarRequest(
        @NotNull Long pacienteId,
        @NotNull Long usuarioId,
        @NotNull LocalDate dataConsulta,
        @NotNull LocalTime horario,
        String especialidade,
        String tipoAtendimento
) {}

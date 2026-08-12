package com.clinicaestoque.dto.consulta;

import com.clinicaestoque.entity.enums.StatusConsulta;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ConsultaRequest(
        @NotNull Long usuarioId,
        String especialidade,
        String tipoAtendimento,
        @NotNull LocalDate dataConsulta,
        @NotNull LocalTime horario,
        @NotNull StatusConsulta status,
        String queixaPrincipal,
        String historiaDoencaAtual,
        String sintomas,
        String diagnostico,
        String cid,
        String observacoesClinicas,
        LocalDate dataRetorno,
        String recomendacoesRetorno,
        String observacoes,
        List<PrescricaoDTO> prescricoes,
        List<ExameDTO> exames,
        List<ProcedimentoDTO> procedimentos,
        List<MaterialConsumidoRequest> materiaisConsumidos
) {}

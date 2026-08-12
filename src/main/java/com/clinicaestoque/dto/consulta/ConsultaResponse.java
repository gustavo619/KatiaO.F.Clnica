package com.clinicaestoque.dto.consulta;

import com.clinicaestoque.entity.enums.StatusConsulta;
import lombok.Builder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Builder
public record ConsultaResponse(
        Long id,
        String medicoNome,
        String especialidade,
        String tipoAtendimento,
        LocalDate dataConsulta,
        LocalTime horario,
        StatusConsulta status,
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
        List<MaterialConsumidoResponse> materiaisConsumidos,
        List<AnexoExameResponse> anexosExames
) {}

package com.clinicaestoque.dto.paciente;

import lombok.Builder;

@Builder
public record PacienteResumo(Long id, String nome) {}

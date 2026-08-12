package com.clinicaestoque.dto.usuario;

import lombok.Builder;

@Builder
public record UsuarioResponse(Long id, String nome, String email, String role) {}

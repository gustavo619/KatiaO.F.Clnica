package com.clinicaestoque.dto.auth;

public record LoginResponse(
        String token,
        Long usuarioId,
        String nome,
        String email,
        String role
) {}

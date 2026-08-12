package com.clinicaestoque.config;

import com.clinicaestoque.exception.ErroResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Antes desta classe existir, uma requisicao sem token (ou com token
 * invalido/expirado) recebia um 401 do proprio Spring Security, sem corpo
 * JSON. O frontend (api.js) espera sempre um corpo { "mensagem": ... } e,
 * ao nao encontrar, mostrava a mensagem generica de fallback "Erro
 * inesperado ao comunicar com o servidor.", escondendo a causa real
 * (nao autenticado). Agora a resposta segue o mesmo formato do resto da API.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                          AuthenticationException authException) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(
                new ErroResponse("Sessao expirada ou nao autenticada. Faca login novamente.")));
    }
}

package com.clinicaestoque.dto.consulta;

import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record AnexoExameResponse(
        Long id,
        String nomeOriginal,
        String tipoMime,
        Long tamanho,
        LocalDateTime dataCriacao,
        /** Caminho relativo (a partir da raiz da API) para baixar/visualizar o arquivo; exige Authorization Bearer. */
        String url
) {}

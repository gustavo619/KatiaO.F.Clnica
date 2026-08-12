package com.clinicaestoque.controller;

import com.clinicaestoque.dto.consulta.ConsultaRequest;
import com.clinicaestoque.dto.consulta.ConsultaResponse;
import com.clinicaestoque.service.ConsultaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/pacientes/{pacienteId}/consultas")
@RequiredArgsConstructor
public class ConsultaController {

    private final ConsultaService consultaService;

    @GetMapping
    public List<ConsultaResponse> listarTimeline(@PathVariable Long pacienteId) {
        return consultaService.listarTimeline(pacienteId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConsultaResponse criar(@PathVariable Long pacienteId, @Valid @RequestBody ConsultaRequest dto) {
        return consultaService.criar(pacienteId, dto);
    }
}

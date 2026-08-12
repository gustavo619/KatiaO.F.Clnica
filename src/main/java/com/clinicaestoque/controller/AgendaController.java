package com.clinicaestoque.controller;

import com.clinicaestoque.dto.consulta.AgendaConsultaAtualizarRequest;
import com.clinicaestoque.dto.consulta.AgendaConsultaCriarRequest;
import com.clinicaestoque.dto.consulta.AgendaConsultaResponse;
import com.clinicaestoque.service.ConsultaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/agenda")
@RequiredArgsConstructor
public class AgendaController {

    private final ConsultaService consultaService;

    @GetMapping("/consultas")
    public List<AgendaConsultaResponse> listar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim
    ) {
        return consultaService.listarAgenda(inicio, fim);
    }

    @PostMapping("/consultas")
    @ResponseStatus(HttpStatus.CREATED)
    public AgendaConsultaResponse criar(@Valid @RequestBody AgendaConsultaCriarRequest dto) {
        return consultaService.criarRapida(dto);
    }

    @PatchMapping("/consultas/{id}")
    public AgendaConsultaResponse atualizar(@PathVariable Long id, @Valid @RequestBody AgendaConsultaAtualizarRequest dto) {
        return consultaService.atualizarAgendamento(id, dto);
    }
}

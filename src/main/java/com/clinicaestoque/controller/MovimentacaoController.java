package com.clinicaestoque.controller;

import com.clinicaestoque.dto.movimentacao.EntradaRequest;
import com.clinicaestoque.dto.movimentacao.MovimentacaoResponse;
import com.clinicaestoque.dto.movimentacao.SaidaRequest;
import com.clinicaestoque.entity.enums.TipoMovimentacao;
import com.clinicaestoque.service.MovimentacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/movimentacoes")
@RequiredArgsConstructor
public class MovimentacaoController {

    private final MovimentacaoService movimentacaoService;

    @PostMapping("/entrada")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimentacaoResponse registrarEntrada(@Valid @RequestBody EntradaRequest dto) {
        return movimentacaoService.registrarEntrada(dto);
    }

    @PostMapping("/saida")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimentacaoResponse registrarSaida(@Valid @RequestBody SaidaRequest dto) {
        return movimentacaoService.registrarSaida(dto);
    }

    @GetMapping
    public List<MovimentacaoResponse> listarHistorico(
            @RequestParam(required = false) Long produtoId,
            @RequestParam(required = false) TipoMovimentacao tipo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim
    ) {
        return movimentacaoService.listarHistorico(produtoId, tipo, dataInicio, dataFim);
    }
}

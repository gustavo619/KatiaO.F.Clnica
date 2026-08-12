package com.clinicaestoque.controller;

import com.clinicaestoque.dto.lote.LoteResponse;
import com.clinicaestoque.service.LoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/lotes")
@RequiredArgsConstructor
public class LoteController {

    private final LoteService loteService;

    @GetMapping
    public List<LoteResponse> listar() {
        return loteService.listar();
    }
}

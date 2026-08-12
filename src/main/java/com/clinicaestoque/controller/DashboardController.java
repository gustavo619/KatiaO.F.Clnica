package com.clinicaestoque.controller;

import com.clinicaestoque.dto.dashboard.*;
import com.clinicaestoque.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public IndicadoresResponse indicadores() {
        return dashboardService.obterIndicadores();
    }

    @GetMapping("/graficos/fluxo-semanal")
    public List<FluxoDiaResponse> fluxoSemanal() {
        return dashboardService.fluxoSemanal();
    }

    @GetMapping("/graficos/fluxo-mensal")
    public List<FluxoMesResponse> fluxoMensal() {
        return dashboardService.fluxoMensal();
    }

    @GetMapping("/graficos/produtos-mais-vendidos")
    public List<ProdutoRankingResponse> produtosMaisVendidos(@RequestParam(defaultValue = "5") int limite) {
        return dashboardService.produtosMaisVendidos(limite);
    }

    @GetMapping("/graficos/produtos-menos-vendidos")
    public List<ProdutoRankingResponse> produtosMenosVendidos(@RequestParam(defaultValue = "5") int limite) {
        return dashboardService.produtosMenosVendidos(limite);
    }

    @GetMapping("/graficos/categorias")
    public List<CategoriaResumoResponse> categorias() {
        return dashboardService.categorias();
    }

    @GetMapping("/graficos/proximos-vencimento")
    public List<VencimentoProximoResponse> proximosVencimento() {
        return dashboardService.proximosVencimento();
    }
}

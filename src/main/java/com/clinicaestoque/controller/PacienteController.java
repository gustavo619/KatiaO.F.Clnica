package com.clinicaestoque.controller;

import com.clinicaestoque.dto.paciente.PacienteRequest;
import com.clinicaestoque.dto.paciente.PacienteResponse;
import com.clinicaestoque.dto.paciente.PacienteResumo;
import com.clinicaestoque.service.PacienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/pacientes")
@RequiredArgsConstructor
public class PacienteController {

    private final PacienteService pacienteService;

    /** Lista simples (apenas ativos) usada no select da tela de Saida. */
    @GetMapping
    public List<PacienteResumo> listar() {
        return pacienteService.listarAtivos();
    }

    /** Busca paginada/filtrada usada na tela de gestao de pacientes. */
    @GetMapping("/busca")
    public Page<PacienteResponse> buscar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return pacienteService.buscar(busca, ativo, page, size);
    }

    @GetMapping("/{id}")
    public PacienteResponse buscarPorId(@PathVariable Long id) {
        return pacienteService.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PacienteResponse criar(@Valid @RequestBody PacienteRequest dto) {
        return pacienteService.criar(dto);
    }

    @PutMapping("/{id}")
    public PacienteResponse atualizar(@PathVariable Long id, @Valid @RequestBody PacienteRequest dto) {
        return pacienteService.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        pacienteService.excluir(id);
    }
}

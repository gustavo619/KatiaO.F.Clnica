package com.clinicaestoque.service;

import com.clinicaestoque.dto.paciente.PacienteRequest;
import com.clinicaestoque.dto.paciente.PacienteResponse;
import com.clinicaestoque.dto.paciente.PacienteResumo;
import com.clinicaestoque.entity.Paciente;
import com.clinicaestoque.exception.RecursoNaoEncontradoException;
import com.clinicaestoque.repository.PacienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PacienteService {

    private final PacienteRepository pacienteRepository;

    @Transactional(readOnly = true)
    public List<PacienteResumo> listarAtivos() {
        return pacienteRepository.findByAtivoTrueOrderByNomeAsc().stream()
                .map(p -> PacienteResumo.builder().id(p.getId()).nome(p.getNome()).build())
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<PacienteResponse> buscar(String busca, Boolean ativo, int page, int size) {
        Page<Paciente> pagina = pacienteRepository.buscar(busca, ativo,
                PageRequest.of(page, size, Sort.by("nome").ascending()));
        return pagina.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PacienteResponse buscarPorId(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    public PacienteResponse criar(PacienteRequest dto) {
        Paciente paciente = new Paciente();
        aplicarDados(paciente, dto);
        paciente.setAtivo(true);
        return toResponse(pacienteRepository.save(paciente));
    }

    @Transactional
    public PacienteResponse atualizar(Long id, PacienteRequest dto) {
        Paciente paciente = buscarEntidade(id);
        aplicarDados(paciente, dto);
        return toResponse(pacienteRepository.save(paciente));
    }

    @Transactional
    public void excluir(Long id) {
        Paciente paciente = buscarEntidade(id);
        paciente.setAtivo(false);
        pacienteRepository.save(paciente);
    }

    protected Paciente buscarEntidade(Long id) {
        return pacienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente nao encontrado."));
    }

    private void aplicarDados(Paciente paciente, PacienteRequest dto) {
        paciente.setNome(dto.nome());
        paciente.setCpf(dto.cpf());
        paciente.setRg(dto.rg());
        paciente.setDataNascimento(dto.dataNascimento());
        paciente.setSexo(dto.sexo());
        paciente.setEstadoCivil(dto.estadoCivil());
        paciente.setTelefone(dto.telefone());
        paciente.setCelular(dto.celular());
        paciente.setEmail(dto.email());
        paciente.setEndereco(dto.endereco());
        paciente.setCidade(dto.cidade());
        paciente.setEstado(dto.estado());
        paciente.setCep(dto.cep());
        paciente.setConvenio(dto.convenio());
        paciente.setNumeroCarteirinha(dto.numeroCarteirinha());
        paciente.setTipoSanguineo(dto.tipoSanguineo());
        paciente.setAlergias(dto.alergias());
        paciente.setDoencasPreExistentes(dto.doencasPreExistentes());
        paciente.setContatoEmergencia(dto.contatoEmergencia());
        paciente.setObservacoes(dto.observacoes());
    }

    private PacienteResponse toResponse(Paciente p) {
        return PacienteResponse.builder()
                .id(p.getId())
                .nome(p.getNome())
                .cpf(p.getCpf())
                .rg(p.getRg())
                .dataNascimento(p.getDataNascimento())
                .sexo(p.getSexo())
                .estadoCivil(p.getEstadoCivil())
                .telefone(p.getTelefone())
                .celular(p.getCelular())
                .email(p.getEmail())
                .endereco(p.getEndereco())
                .cidade(p.getCidade())
                .estado(p.getEstado())
                .cep(p.getCep())
                .convenio(p.getConvenio())
                .numeroCarteirinha(p.getNumeroCarteirinha())
                .tipoSanguineo(p.getTipoSanguineo())
                .alergias(p.getAlergias())
                .doencasPreExistentes(p.getDoencasPreExistentes())
                .contatoEmergencia(p.getContatoEmergencia())
                .observacoes(p.getObservacoes())
                .ativo(p.getAtivo())
                .build();
    }
}

package com.clinicaestoque.service;

import com.clinicaestoque.dto.paciente.PacienteRequest;
import com.clinicaestoque.dto.paciente.PacienteResponse;
import com.clinicaestoque.dto.paciente.PacienteResumo;
import com.clinicaestoque.entity.Paciente;
import com.clinicaestoque.exception.RecursoNaoEncontradoException;
import com.clinicaestoque.repository.PacienteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PacienteServiceTest {

    @Mock private PacienteRepository pacienteRepository;

    @InjectMocks
    private PacienteService pacienteService;

    private PacienteRequest criarRequestPadrao() {
        return new PacienteRequest(
                "Maria da Silva", "123.456.789-00", null, null, null, null,
                "(44) 3333-4444", "(44) 99999-8888", "maria@email.com",
                null, null, null, null, null, null, null, null, null, null, null
        );
    }

    @Test
    void criarDevePersistirPacienteAtivoComTelefoneECelular() {
        when(pacienteRepository.save(any(Paciente.class))).thenAnswer(inv -> {
            Paciente p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        PacienteResponse resposta = pacienteService.criar(criarRequestPadrao());

        assertThat(resposta.nome()).isEqualTo("Maria da Silva");
        assertThat(resposta.telefone()).isEqualTo("(44) 3333-4444");
        assertThat(resposta.celular()).isEqualTo("(44) 99999-8888");
        assertThat(resposta.ativo()).isTrue();
    }

    @Test
    void atualizarPacienteInexistenteDeveLancarRecursoNaoEncontrado() {
        when(pacienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pacienteService.atualizar(99L, criarRequestPadrao()))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void atualizarDeveSobrescreverOsDadosDoPacienteExistente() {
        Paciente existente = Paciente.builder().id(5L).nome("Nome Antigo").ativo(true).build();
        when(pacienteRepository.findById(5L)).thenReturn(Optional.of(existente));
        when(pacienteRepository.save(any(Paciente.class))).thenAnswer(inv -> inv.getArgument(0));

        PacienteResponse resposta = pacienteService.atualizar(5L, criarRequestPadrao());

        assertThat(resposta.nome()).isEqualTo("Maria da Silva");
    }

    @Test
    void excluirDeveDesativarSemRemoverORegistro() {
        Paciente existente = Paciente.builder().id(7L).nome("Paciente X").ativo(true).build();
        when(pacienteRepository.findById(7L)).thenReturn(Optional.of(existente));

        pacienteService.excluir(7L);

        assertThat(existente.getAtivo()).isFalse();
    }

    @Test
    void listarAtivosDeveRetornarApenasResumoDeIdENome() {
        Paciente p = Paciente.builder().id(1L).nome("Ana Souza").ativo(true).build();
        when(pacienteRepository.findByAtivoTrueOrderByNomeAsc()).thenReturn(List.of(p));

        List<PacienteResumo> resultado = pacienteService.listarAtivos();

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).nome()).isEqualTo("Ana Souza");
    }

    @Test
    void buscarDeveDelegarParaORepositorioComPaginacao() {
        Paciente p = Paciente.builder().id(1L).nome("Carla Lima").ativo(true).build();
        Page<Paciente> pagina = new PageImpl<>(List.of(p), PageRequest.of(0, 10), 1);
        when(pacienteRepository.buscar(eq("Carla"), eq(true), any())).thenReturn(pagina);

        Page<PacienteResponse> resultado = pacienteService.buscar("Carla", true, 0, 10);

        assertThat(resultado.getTotalElements()).isEqualTo(1);
        assertThat(resultado.getContent().get(0).nome()).isEqualTo("Carla Lima");
    }

    private static String eq(String valor) {
        return org.mockito.ArgumentMatchers.eq(valor);
    }

    private static Boolean eq(Boolean valor) {
        return org.mockito.ArgumentMatchers.eq(valor);
    }
}

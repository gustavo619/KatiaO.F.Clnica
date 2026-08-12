package com.clinicaestoque.service;

import com.clinicaestoque.dto.consulta.AgendaConsultaAtualizarRequest;
import com.clinicaestoque.dto.consulta.AgendaConsultaCriarRequest;
import com.clinicaestoque.dto.consulta.AgendaConsultaResponse;
import com.clinicaestoque.entity.Consulta;
import com.clinicaestoque.entity.Paciente;
import com.clinicaestoque.entity.Usuario;
import com.clinicaestoque.entity.enums.StatusConsulta;
import com.clinicaestoque.exception.NegocioException;
import com.clinicaestoque.exception.RecursoNaoEncontradoException;
import com.clinicaestoque.notification.NotificationService;
import com.clinicaestoque.repository.ConsultaRepository;
import com.clinicaestoque.repository.ExameAnexoRepository;
import com.clinicaestoque.repository.ProdutoRepository;
import com.clinicaestoque.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConsultaServiceTest {

    @Mock private ConsultaRepository consultaRepository;
    @Mock private ProdutoRepository produtoRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PacienteService pacienteService;
    @Mock private MovimentacaoService movimentacaoService;
    @Mock private ExameAnexoRepository exameAnexoRepository;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private ConsultaService consultaService;

    private Paciente paciente;
    private Usuario medico;

    @BeforeEach
    void configurar() {
        paciente = Paciente.builder().id(1L).nome("Fernanda Alves").ativo(true).build();
        medico = Usuario.builder().id(2L).nome("Dr. João").build();
    }

    @Test
    void criarRapidaComHorarioLivreDeveSalvarEDispararConfirmacao() {
        when(pacienteService.buscarEntidade(1L)).thenReturn(paciente);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(medico));
        when(consultaRepository.existsByUsuario_IdAndDataConsultaAndHorarioAndStatusNot(
                eq(2L), any(LocalDate.class), any(LocalTime.class), eq(StatusConsulta.CANCELADA))).thenReturn(false);
        when(consultaRepository.save(any(Consulta.class))).thenAnswer(inv -> {
            Consulta c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        AgendaConsultaCriarRequest dto = new AgendaConsultaCriarRequest(1L, 2L, LocalDate.now().plusDays(1), LocalTime.of(14, 0), "Dermatologia", "Consulta");
        AgendaConsultaResponse resposta = consultaService.criarRapida(dto);

        assertThat(resposta.pacienteNome()).isEqualTo("Fernanda Alves");
        assertThat(resposta.status()).isEqualTo(StatusConsulta.AGENDADA);
        verify(notificationService).enviarConfirmacaoConsulta(any(Consulta.class));
    }

    @Test
    void criarRapidaComHorarioOcupadoPeloMesmoProfissionalDeveLancarNegocioException() {
        when(pacienteService.buscarEntidade(1L)).thenReturn(paciente);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(medico));
        when(consultaRepository.existsByUsuario_IdAndDataConsultaAndHorarioAndStatusNot(
                eq(2L), any(LocalDate.class), any(LocalTime.class), eq(StatusConsulta.CANCELADA))).thenReturn(true);

        AgendaConsultaCriarRequest dto = new AgendaConsultaCriarRequest(1L, 2L, LocalDate.now().plusDays(1), LocalTime.of(14, 0), null, null);

        assertThatThrownBy(() -> consultaService.criarRapida(dto)).isInstanceOf(NegocioException.class);

        verify(consultaRepository, never()).save(any());
        verifyNoInteractions(notificationService);
    }

    @Test
    void atualizarAgendamentoParaCanceladaNaoDeveChecarConflito() {
        Consulta existente = Consulta.builder().id(20L).paciente(paciente).usuario(medico)
                .dataConsulta(LocalDate.now()).horario(LocalTime.of(10, 0)).status(StatusConsulta.AGENDADA).build();
        when(consultaRepository.findById(20L)).thenReturn(Optional.of(existente));
        when(consultaRepository.save(any(Consulta.class))).thenAnswer(inv -> inv.getArgument(0));

        AgendaConsultaAtualizarRequest dto = new AgendaConsultaAtualizarRequest(LocalDate.now(), LocalTime.of(10, 0), StatusConsulta.CANCELADA, null, null);
        AgendaConsultaResponse resposta = consultaService.atualizarAgendamento(20L, dto);

        assertThat(resposta.status()).isEqualTo(StatusConsulta.CANCELADA);
        verify(consultaRepository, never()).existsByUsuario_IdAndDataConsultaAndHorarioAndStatusNotAndIdNot(any(), any(), any(), any(), any());
    }

    @Test
    void atualizarAgendamentoReagendandoParaHorarioConflitanteDeveLancarNegocioException() {
        Consulta existente = Consulta.builder().id(21L).paciente(paciente).usuario(medico)
                .dataConsulta(LocalDate.now()).horario(LocalTime.of(10, 0)).status(StatusConsulta.AGENDADA).build();
        when(consultaRepository.findById(21L)).thenReturn(Optional.of(existente));
        when(consultaRepository.existsByUsuario_IdAndDataConsultaAndHorarioAndStatusNotAndIdNot(
                eq(2L), any(LocalDate.class), any(LocalTime.class), eq(StatusConsulta.CANCELADA), eq(21L))).thenReturn(true);

        AgendaConsultaAtualizarRequest dto = new AgendaConsultaAtualizarRequest(LocalDate.now(), LocalTime.of(11, 0), StatusConsulta.AGENDADA, null, null);

        assertThatThrownBy(() -> consultaService.atualizarAgendamento(21L, dto)).isInstanceOf(NegocioException.class);
        verify(consultaRepository, never()).save(any());
    }

    @Test
    void atualizarAgendamentoDeConsultaInexistenteDeveLancarRecursoNaoEncontrado() {
        when(consultaRepository.findById(999L)).thenReturn(Optional.empty());

        AgendaConsultaAtualizarRequest dto = new AgendaConsultaAtualizarRequest(LocalDate.now(), LocalTime.of(9, 0), StatusConsulta.AGENDADA, null, null);

        assertThatThrownBy(() -> consultaService.atualizarAgendamento(999L, dto))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}

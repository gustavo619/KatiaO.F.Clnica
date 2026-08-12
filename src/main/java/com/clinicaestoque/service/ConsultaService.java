package com.clinicaestoque.service;

import com.clinicaestoque.dto.consulta.*;
import com.clinicaestoque.entity.*;
import com.clinicaestoque.entity.enums.StatusConsulta;
import com.clinicaestoque.exception.NegocioException;
import com.clinicaestoque.exception.RecursoNaoEncontradoException;
import com.clinicaestoque.notification.NotificationService;
import com.clinicaestoque.repository.ConsultaRepository;
import com.clinicaestoque.repository.ExameAnexoRepository;
import com.clinicaestoque.repository.ProdutoRepository;
import com.clinicaestoque.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ConsultaService {

    private final ConsultaRepository consultaRepository;
    private final ProdutoRepository produtoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PacienteService pacienteService;
    private final MovimentacaoService movimentacaoService;
    private final ExameAnexoRepository exameAnexoRepository;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public List<ConsultaResponse> listarTimeline(Long pacienteId) {
        Paciente paciente = pacienteService.buscarEntidade(pacienteId);
        return consultaRepository.findByPacienteOrderByDataConsultaDescHorarioDesc(paciente).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ConsultaResponse criar(Long pacienteId, ConsultaRequest dto) {
        Paciente paciente = pacienteService.buscarEntidade(pacienteId);
        Usuario medico = usuarioRepository.findById(dto.usuarioId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuario/enfermeiro responsavel nao encontrado."));

        validarConflitoHorario(medico.getId(), dto.dataConsulta(), dto.horario(), null);

        Consulta consulta = Consulta.builder()
                .paciente(paciente)
                .usuario(medico)
                .especialidade(dto.especialidade())
                .tipoAtendimento(dto.tipoAtendimento())
                .dataConsulta(dto.dataConsulta())
                .horario(dto.horario())
                .status(dto.status())
                .queixaPrincipal(dto.queixaPrincipal())
                .historiaDoencaAtual(dto.historiaDoencaAtual())
                .sintomas(dto.sintomas())
                .diagnostico(dto.diagnostico())
                .cid(dto.cid())
                .observacoesClinicas(dto.observacoesClinicas())
                .dataRetorno(dto.dataRetorno())
                .recomendacoesRetorno(dto.recomendacoesRetorno())
                .observacoes(dto.observacoes())
                .build();

        if (dto.prescricoes() != null) {
            for (PrescricaoDTO p : dto.prescricoes()) {
                consulta.getPrescricoes().add(ItemPrescricao.builder()
                        .consulta(consulta)
                        .medicamento(p.medicamento())
                        .posologia(p.posologia())
                        .tempoTratamento(p.tempoTratamento())
                        .build());
            }
        }

        if (dto.exames() != null) {
            for (ExameDTO e : dto.exames()) {
                consulta.getExames().add(Exame.builder()
                        .consulta(consulta)
                        .nomeExame(e.nomeExame())
                        .resultado(e.resultado())
                        .build());
            }
        }

        if (dto.procedimentos() != null) {
            for (ProcedimentoDTO p : dto.procedimentos()) {
                consulta.getProcedimentos().add(Procedimento.builder()
                        .consulta(consulta)
                        .descricao(p.descricao())
                        .build());
            }
        }

        consulta = consultaRepository.save(consulta);

        // Materiais consumidos: cada item baixa estoque via FIFO (lote mais
        // proximo do vencimento primeiro) e fica vinculado a movimentacao gerada.
        if (dto.materiaisConsumidos() != null) {
            for (MaterialConsumidoRequest m : dto.materiaisConsumidos()) {
                Produto produto = produtoRepository.findById(m.produtoId())
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Produto do material consumido nao encontrado."));

                List<Movimentacao> geradas = movimentacaoService.consumirEstoqueFifo(
                        produto, m.quantidade(), paciente,
                        "Uso em consulta #" + consulta.getId());

                for (Movimentacao mov : geradas) {
                    consulta.getMateriaisConsumidos().add(MaterialConsumido.builder()
                            .consulta(consulta)
                            .produto(produto)
                            .movimentacao(mov)
                            .quantidade(mov.getQuantidade())
                            .build());
                }
            }
            consulta = consultaRepository.save(consulta);
        }

        notificarSeAgendada(consulta);

        return toResponse(consulta);
    }

    private void notificarSeAgendada(Consulta consulta) {
        if (consulta.getStatus() == StatusConsulta.AGENDADA) {
            notificationService.enviarConfirmacaoConsulta(consulta);
        }
    }

    private ConsultaResponse toResponse(Consulta c) {
        List<PrescricaoDTO> prescricoes = new ArrayList<>();
        c.getPrescricoes().forEach(p -> prescricoes.add(new PrescricaoDTO(p.getMedicamento(), p.getPosologia(), p.getTempoTratamento())));

        List<ExameDTO> exames = new ArrayList<>();
        c.getExames().forEach(e -> exames.add(new ExameDTO(e.getNomeExame(), e.getResultado())));

        List<ProcedimentoDTO> procedimentos = new ArrayList<>();
        c.getProcedimentos().forEach(p -> procedimentos.add(new ProcedimentoDTO(p.getDescricao())));

        List<MaterialConsumidoResponse> materiais = new ArrayList<>();
        c.getMateriaisConsumidos().forEach(m -> materiais.add(MaterialConsumidoResponse.builder()
                .produtoNome(m.getProduto().getNome())
                .quantidade(m.getQuantidade())
                .build()));

        List<AnexoExameResponse> anexosExames = exameAnexoRepository.findByConsulta_IdOrderByDataCriacaoAsc(c.getId()).stream()
                .map(a -> AnexoExameResponse.builder()
                        .id(a.getId())
                        .nomeOriginal(a.getNomeOriginal())
                        .tipoMime(a.getTipoMime())
                        .tamanho(a.getTamanho())
                        .dataCriacao(a.getDataCriacao())
                        .url("/consultas/" + c.getId() + "/anexos/" + a.getId() + "/arquivo")
                        .build())
                .toList();

        return ConsultaResponse.builder()
                .id(c.getId())
                .medicoNome(c.getUsuario().getNome())
                .especialidade(c.getEspecialidade())
                .tipoAtendimento(c.getTipoAtendimento())
                .dataConsulta(c.getDataConsulta())
                .horario(c.getHorario())
                .status(c.getStatus())
                .queixaPrincipal(c.getQueixaPrincipal())
                .historiaDoencaAtual(c.getHistoriaDoencaAtual())
                .sintomas(c.getSintomas())
                .diagnostico(c.getDiagnostico())
                .cid(c.getCid())
                .observacoesClinicas(c.getObservacoesClinicas())
                .dataRetorno(c.getDataRetorno())
                .recomendacoesRetorno(c.getRecomendacoesRetorno())
                .observacoes(c.getObservacoes())
                .prescricoes(prescricoes)
                .exames(exames)
                .procedimentos(procedimentos)
                .materiaisConsumidos(materiais)
                .anexosExames(anexosExames)
                .build();
    }

    /* ============================================================
       Agenda: listagem por periodo, criacao rapida e atualizacao de
       status/horario. Reaproveita a mesma entidade Consulta e o mesmo
       enum StatusConsulta -- nao duplica nada, so oferece um jeito mais
       direto de reservar/gerenciar horarios sem passar pelo formulario
       clinico completo.
       ============================================================ */

    @Transactional(readOnly = true)
    public List<AgendaConsultaResponse> listarAgenda(LocalDate inicio, LocalDate fim) {
        if (inicio.isAfter(fim)) {
            throw new NegocioException("Data inicial da agenda nao pode ser depois da data final.");
        }
        return consultaRepository.findByDataConsultaBetween(inicio, fim).stream()
                .map(this::toAgendaResponse)
                .toList();
    }

    @Transactional
    public AgendaConsultaResponse criarRapida(AgendaConsultaCriarRequest dto) {
        Paciente paciente = pacienteService.buscarEntidade(dto.pacienteId());
        Usuario medico = usuarioRepository.findById(dto.usuarioId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuario/enfermeiro responsavel nao encontrado."));

        validarConflitoHorario(medico.getId(), dto.dataConsulta(), dto.horario(), null);

        Consulta consulta = Consulta.builder()
                .paciente(paciente)
                .usuario(medico)
                .dataConsulta(dto.dataConsulta())
                .horario(dto.horario())
                .especialidade(dto.especialidade())
                .tipoAtendimento(dto.tipoAtendimento())
                .status(StatusConsulta.AGENDADA)
                .build();

        consulta = consultaRepository.save(consulta);
        notificarSeAgendada(consulta);
        return toAgendaResponse(consulta);
    }

    @Transactional
    public AgendaConsultaResponse atualizarAgendamento(Long consultaId, AgendaConsultaAtualizarRequest dto) {
        Consulta consulta = consultaRepository.findById(consultaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Consulta nao encontrada."));

        // So reprecisa checar conflito se a consulta esta realmente ocupando
        // um horario (cancelar nunca gera conflito com ela mesma).
        if (dto.status() != StatusConsulta.CANCELADA) {
            validarConflitoHorario(consulta.getUsuario().getId(), dto.dataConsulta(), dto.horario(), consulta.getId());
        }

        consulta.setDataConsulta(dto.dataConsulta());
        consulta.setHorario(dto.horario());
        consulta.setStatus(dto.status());
        consulta.setEspecialidade(dto.especialidade());
        consulta.setTipoAtendimento(dto.tipoAtendimento());

        return toAgendaResponse(consultaRepository.save(consulta));
    }

    private void validarConflitoHorario(Long usuarioId, LocalDate data, LocalTime horario, Long consultaIdParaIgnorar) {
        boolean conflito = consultaIdParaIgnorar == null
                ? consultaRepository.existsByUsuario_IdAndDataConsultaAndHorarioAndStatusNot(usuarioId, data, horario, StatusConsulta.CANCELADA)
                : consultaRepository.existsByUsuario_IdAndDataConsultaAndHorarioAndStatusNotAndIdNot(usuarioId, data, horario, StatusConsulta.CANCELADA, consultaIdParaIgnorar);

        if (conflito) {
            throw new NegocioException("Ja existe uma consulta marcada para esse profissional nesse mesmo dia e horario.");
        }
    }

    private AgendaConsultaResponse toAgendaResponse(Consulta c) {
        return AgendaConsultaResponse.builder()
                .id(c.getId())
                .pacienteId(c.getPaciente().getId())
                .pacienteNome(c.getPaciente().getNome())
                .usuarioId(c.getUsuario().getId())
                .medicoNome(c.getUsuario().getNome())
                .dataConsulta(c.getDataConsulta())
                .horario(c.getHorario())
                .especialidade(c.getEspecialidade())
                .tipoAtendimento(c.getTipoAtendimento())
                .status(c.getStatus())
                .build();
    }
}

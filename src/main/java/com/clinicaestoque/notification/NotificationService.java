package com.clinicaestoque.notification;

import com.clinicaestoque.entity.Consulta;
import com.clinicaestoque.entity.Paciente;
import com.clinicaestoque.entity.enums.StatusConsulta;
import com.clinicaestoque.exception.NegocioException;
import com.clinicaestoque.exception.RecursoNaoEncontradoException;
import com.clinicaestoque.repository.ConsultaRepository;
import com.clinicaestoque.util.NumeroTelefoneUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;

/**
 * Arquitetura: Consulta -> NotificationService -> WhatsAppService -> API.
 *
 * Esta classe NUNCA fala HTTP nem sabe nada sobre Meta/WhatsApp Cloud API
 * -- isso e responsabilidade do WhatsAppService (interface), injetado
 * aqui. Trocar de provedor no futuro significa so trocar qual implementacao
 * de WhatsAppService esta no contexto Spring; nada aqui muda.
 *
 * Toda notificacao exige uma Consulta real e ja persistida (nunca manda
 * mensagem "solta" pra um paciente sem consulta/retorno associado). Falha
 * de envio nunca propaga como excecao pro chamador -- e best-effort,
 * registrado em log; nao pode derrubar o cadastro da consulta.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final WhatsAppService whatsAppService;
    private final ConsultaRepository consultaRepository;

    /** Chamado logo apos marcar uma consulta nova (status AGENDADA). Nunca lanca excecao. */
    public void enviarConfirmacaoConsulta(Consulta consulta) {
        String mensagem = String.format(
                "Olá, %s! Sua consulta na Clínica foi confirmada para o dia %s às %s%s. Qualquer imprevisto, entre em contato conosco.",
                primeiroNome(consulta.getPaciente()),
                consulta.getDataConsulta().format(FORMATO_DATA),
                consulta.getHorario().format(FORMATO_HORA),
                consulta.getEspecialidade() != null && !consulta.getEspecialidade().isBlank() ? " (" + consulta.getEspecialidade() + ")" : ""
        );
        enviarParaPacienteDaConsulta(consulta, mensagem, "confirmacao");
    }

    /** Lembrete de consulta próxima (ex.: disparado manualmente ou por uma rotina agendada no futuro). */
    @Transactional(readOnly = true)
    public void enviarLembreteConsulta(Long consultaId) {
        Consulta consulta = buscarConsultaValida(consultaId);
        String mensagem = String.format(
                "Olá, %s! Passando pra lembrar da sua consulta amanhã, dia %s às %s. Até lá!",
                primeiroNome(consulta.getPaciente()),
                consulta.getDataConsulta().format(FORMATO_DATA),
                consulta.getHorario().format(FORMATO_HORA)
        );
        enviarParaPacienteDaConsulta(consulta, mensagem, "lembrete");
    }

    /** Aviso de retorno (usa o campo dataRetorno já existente na consulta -- exige que ele esteja preenchido). */
    @Transactional(readOnly = true)
    public void enviarAvisoRetorno(Long consultaId) {
        Consulta consulta = buscarConsultaValida(consultaId);
        if (consulta.getDataRetorno() == null) {
            throw new NegocioException("Esta consulta nao tem uma data de retorno cadastrada.");
        }
        String mensagem = String.format(
                "Olá, %s! Não esqueça do seu retorno na Clínica marcado para %s.%s",
                primeiroNome(consulta.getPaciente()),
                consulta.getDataRetorno().format(FORMATO_DATA),
                consulta.getRecomendacoesRetorno() != null && !consulta.getRecomendacoesRetorno().isBlank()
                        ? " " + consulta.getRecomendacoesRetorno() : ""
        );
        enviarParaPacienteDaConsulta(consulta, mensagem, "aviso_retorno");
    }

    private Consulta buscarConsultaValida(Long consultaId) {
        Consulta consulta = consultaRepository.findById(consultaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Consulta nao encontrada."));
        if (consulta.getStatus() == StatusConsulta.CANCELADA) {
            throw new NegocioException("Nao e possivel notificar uma consulta cancelada.");
        }
        return consulta;
    }

    private void enviarParaPacienteDaConsulta(Consulta consulta, String mensagem, String tipoNotificacao) {
        try {
            Paciente paciente = consulta.getPaciente();
            String telefoneOriginal = (paciente.getCelular() != null && !paciente.getCelular().isBlank())
                    ? paciente.getCelular() : paciente.getTelefone();

            if (telefoneOriginal == null || telefoneOriginal.isBlank()) {
                log.warn("Notificacao '{}' NAO enviada -- paciente id={} nao possui telefone cadastrado (consulta id={}).",
                        tipoNotificacao, paciente.getId(), consulta.getId());
                return;
            }

            String numeroNormalizado = NumeroTelefoneUtil.normalizarParaWhatsApp(telefoneOriginal);
            ResultadoEnvioWhatsApp resultado = whatsAppService.enviarMensagemTexto(numeroNormalizado, mensagem);

            if (resultado.sucesso()) {
                log.info("Notificacao '{}' enviada com sucesso -- consulta id={} paciente id={} idMensagem={}.",
                        tipoNotificacao, consulta.getId(), paciente.getId(), resultado.idMensagem());
            } else {
                log.warn("Notificacao '{}' NAO enviada -- consulta id={} paciente id={} motivo={}.",
                        tipoNotificacao, consulta.getId(), paciente.getId(), resultado.erro());
            }
        } catch (Exception e) {
            // Envio de notificacao e sempre best-effort: nunca pode quebrar o fluxo de negocio (criar/editar consulta) que a disparou.
            log.error("Erro inesperado ao tentar enviar notificacao '{}' da consulta id={}: {}", tipoNotificacao, consulta.getId(), e.getMessage(), e);
        }
    }

    private String primeiroNome(Paciente paciente) {
        String nome = paciente.getNome();
        if (nome == null || nome.isBlank()) return "";
        return nome.trim().split("\\s+")[0];
    }
}

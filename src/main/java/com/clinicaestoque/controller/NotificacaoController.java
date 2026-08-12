package com.clinicaestoque.controller;

import com.clinicaestoque.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Disparo manual de notificacoes por WhatsApp (a confirmacao de consulta
 * ja acontece automaticamente ao marcar uma consulta -- ver
 * ConsultaService.notificarSeAgendada). Estes endpoints cobrem os casos
 * que fazem mais sentido como acao explicita da equipe: lembrete de
 * consulta proxima e aviso de retorno.
 *
 * Protegidos pela mesma regra padrao (anyRequest().authenticated()) --
 * nenhum permitAll novo foi adicionado.
 */
@RestController
@RequestMapping("/notificacoes/consultas")
@RequiredArgsConstructor
public class NotificacaoController {

    private final NotificationService notificationService;

    @PostMapping("/{consultaId}/lembrete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void enviarLembrete(@PathVariable Long consultaId) {
        notificationService.enviarLembreteConsulta(consultaId);
    }

    @PostMapping("/{consultaId}/aviso-retorno")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void enviarAvisoRetorno(@PathVariable Long consultaId) {
        notificationService.enviarAvisoRetorno(consultaId);
    }
}

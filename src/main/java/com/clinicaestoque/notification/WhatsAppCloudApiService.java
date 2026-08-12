package com.clinicaestoque.notification;

import com.clinicaestoque.util.NumeroTelefoneUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Envia mensagens via Meta WhatsApp Cloud API oficial
 * (https://developers.facebook.com/docs/whatsapp/cloud-api).
 *
 * NUNCA tem token/credencial hardcoded aqui -- tudo vem de
 * application.properties, que por sua vez le de variaveis de ambiente
 * (WHATSAPP_TOKEN, WHATSAPP_PHONE_NUMBER_ID). Sem essas variaveis
 * configuradas (ou com whatsapp.api.enabled=false, que e o padrao),
 * nenhuma chamada externa e feita -- so loga que o envio foi pulado.
 *
 * Nao usa nenhuma dependencia nova: RestTemplate ja vem com o
 * spring-boot-starter-web que o projeto ja tem.
 */
@Service
@Slf4j
public class WhatsAppCloudApiService implements WhatsAppService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${whatsapp.api.enabled}")
    private boolean habilitado;

    @Value("${whatsapp.api.token}")
    private String token;

    @Value("${whatsapp.api.phone-number-id}")
    private String phoneNumberId;

    @Value("${whatsapp.api.base-url}")
    private String baseUrl;

    @Override
    public ResultadoEnvioWhatsApp enviarMensagemTexto(String numeroDestino, String mensagem) {
        String numeroMascarado = NumeroTelefoneUtil.mascarar(numeroDestino);

        if (!habilitado) {
            log.info("Integracao WhatsApp desabilitada (whatsapp.api.enabled=false) -- mensagem NAO enviada para {}. " +
                    "Configure WHATSAPP_ENABLED=true, WHATSAPP_TOKEN e WHATSAPP_PHONE_NUMBER_ID pra habilitar.", numeroMascarado);
            return ResultadoEnvioWhatsApp.falha("Integracao WhatsApp desabilitada (whatsapp.api.enabled=false).");
        }

        if (token == null || token.isBlank() || phoneNumberId == null || phoneNumberId.isBlank()) {
            log.warn("Tentativa de envio WhatsApp para {} sem token/Phone Number ID configurados.", numeroMascarado);
            return ResultadoEnvioWhatsApp.falha("Credenciais do WhatsApp Business (token/Phone Number ID) nao configuradas.");
        }

        String url = baseUrl + "/" + phoneNumberId + "/messages";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> corpo = Map.of(
                "messaging_product", "whatsapp",
                "to", numeroDestino,
                "type", "text",
                "text", Map.of("body", mensagem)
        );

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resposta = restTemplate.postForObject(url, new HttpEntity<>(corpo, headers), Map.class);
            String idMensagem = extrairIdMensagem(resposta);
            log.info("Mensagem WhatsApp enviada com sucesso para {} (id={}).", numeroMascarado, idMensagem);
            return ResultadoEnvioWhatsApp.sucesso(idMensagem);
        } catch (RestClientException e) {
            log.error("Falha ao enviar mensagem WhatsApp para {}: {}", numeroMascarado, e.getMessage());
            return ResultadoEnvioWhatsApp.falha("Falha ao comunicar com a API do WhatsApp: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private String extrairIdMensagem(Map<String, Object> resposta) {
        try {
            var mensagens = (Iterable<Map<String, Object>>) resposta.get("messages");
            for (Map<String, Object> m : mensagens) {
                return String.valueOf(m.get("id"));
            }
        } catch (Exception ignorado) {
            // Resposta em formato inesperado nao deve quebrar o fluxo -- so nao teremos o id pro log.
        }
        return null;
    }
}

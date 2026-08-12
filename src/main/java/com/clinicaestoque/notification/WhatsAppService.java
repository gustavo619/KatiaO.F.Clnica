package com.clinicaestoque.notification;

/**
 * Abstracao do provedor de envio de WhatsApp. A ideia de ter uma interface
 * aqui (em vez de chamar a API do WhatsApp Business direto do
 * NotificationService) e permitir trocar de provedor no futuro (outro
 * BSP, outra API) sem mexer em nada que decide O QUE e QUANDO mandar
 * mensagem -- so a implementacao concreta (WhatsAppCloudApiService) muda.
 */
public interface WhatsAppService {

    /**
     * @param numeroDestinoFormatoInternacional so digitos, com codigo do pais (ex.: "5544999999999")
     * @param mensagem texto simples da mensagem
     */
    ResultadoEnvioWhatsApp enviarMensagemTexto(String numeroDestinoFormatoInternacional, String mensagem);
}

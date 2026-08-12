package com.clinicaestoque.notification;

/** Resultado de uma tentativa de envio, seja sucesso ou falha -- nunca lanca excecao pro chamador. */
public record ResultadoEnvioWhatsApp(boolean sucesso, String idMensagem, String erro) {

    public static ResultadoEnvioWhatsApp sucesso(String idMensagem) {
        return new ResultadoEnvioWhatsApp(true, idMensagem, null);
    }

    public static ResultadoEnvioWhatsApp falha(String motivo) {
        return new ResultadoEnvioWhatsApp(false, null, motivo);
    }
}

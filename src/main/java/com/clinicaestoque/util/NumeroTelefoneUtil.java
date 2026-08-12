package com.clinicaestoque.util;

/**
 * Normaliza um telefone cadastrado (com ou sem +55, com espaços,
 * parenteses, hifens etc.) para o formato so-digitos com codigo do pais
 * que a API do WhatsApp espera (ex.: 5544999999999). Mesma logica usada
 * no frontend (botao "Conversar"), pra manter os dois consistentes.
 */
public final class NumeroTelefoneUtil {

    private NumeroTelefoneUtil() {
    }

    public static String normalizarParaWhatsApp(String numero) {
        if (numero == null) return null;

        String digitos = numero.replaceAll("\\D", "");
        digitos = digitos.replaceFirst("^0+", ""); // remove zeros a esquerda (ex.: prefixo internacional "00")

        if (digitos.isEmpty()) return "";

        if (!digitos.startsWith("55")) {
            digitos = "55" + digitos;
        }
        return digitos;
    }

    /** Mascara o numero pra aparecer nos logs sem expor o telefone completo (ex.: 55****9012). */
    public static String mascarar(String numeroNormalizado) {
        if (numeroNormalizado == null || numeroNormalizado.length() < 4) return "****";
        return "55****" + numeroNormalizado.substring(numeroNormalizado.length() - 4);
    }
}

package com.saasgestao.common;

/** Utilitários para CPF/CNPJ. */
public final class Documents {

    /** Vazio, 11 ou 14 dígitos, com ou sem pontuação. (Não valida os dígitos verificadores.) */
    public static final String CPF_CNPJ_REGEX =
            "^$|^(\\d{11}|\\d{14}|\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}|\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2})$";

    private Documents() {}

    /** Guarda sempre só os dígitos, para que "123.456.789-00" e "12345678900" sejam o mesmo documento. */
    public static String normalize(String document) {
        if (document == null || document.isBlank()) {
            return null;
        }
        return document.replaceAll("\\D", "");
    }
}

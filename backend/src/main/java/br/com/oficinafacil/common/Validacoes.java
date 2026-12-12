package br.com.oficinafacil.common;

import java.util.regex.Pattern;

public final class Validacoes {

    public static final int NOME_MAX = 160;
    public static final int CIDADE_MAX = 120;
    public static final int EMAIL_MAX = 180;
    public static final int SENHA_MIN = 6;
    public static final int SENHA_MAX = 72;
    public static final int MODELO_MAX = 120;
    public static final int ITEM_MAX = 255;
    public static final int PROBLEMA_MAX = 2000;
    public static final int MOTIVO_MAX = 255;
    public static final int PIX_MAX = 77;
    public static final long KM_MAX = 9_999_999L;

    private static final Pattern NOME_PADRAO = Pattern.compile(
            "^[\\p{L}\\p{N}][\\p{L}\\p{N} .,'&/+\\-]{1,159}$");
    private static final Pattern CIDADE_PADRAO = Pattern.compile(
            "^[\\p{L}][\\p{L} .'-]{1,119}$");
    private static final Pattern MODELO_PADRAO = Pattern.compile(
            "^[\\p{L}\\p{N}][\\p{L}\\p{N} ./+-]{0,119}$");
    private static final Pattern EMAIL_PADRAO = Pattern.compile(
            "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,24}$");
    private static final Pattern OTP_PADRAO = Pattern.compile("^\\d{6}$");
    private static final Pattern UUID_PADRAO = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private static final Pattern EVP_PADRAO = Pattern.compile("^[0-9a-fA-F]{32}$");
    private static final Pattern TEM_LETRA_OU_NUMERO = Pattern.compile(".*[\\p{L}\\p{N}].*");

    private Validacoes() {}

    public static boolean nome(String valor) {
        return cabe(valor, 2, NOME_MAX) && NOME_PADRAO.matcher(valor.trim()).matches();
    }

    public static boolean cidade(String valor) {
        if (valor == null || valor.isBlank()) {
            return true;
        }
        return cabe(valor, 2, CIDADE_MAX) && CIDADE_PADRAO.matcher(valor.trim()).matches();
    }

    public static boolean modelo(String valor) {
        if (valor == null || valor.isBlank()) {
            return true;
        }
        return cabe(valor, 1, MODELO_MAX) && MODELO_PADRAO.matcher(valor.trim()).matches();
    }

    public static boolean email(String valor) {
        return valor != null
                && cabe(valor, 6, EMAIL_MAX)
                && EMAIL_PADRAO.matcher(valor.trim()).matches();
    }

    public static boolean senha(String valor) {
        return valor != null && valor.length() >= SENHA_MIN && valor.length() <= SENHA_MAX;
    }

    public static boolean codigoOtp(String valor) {
        return valor != null && OTP_PADRAO.matcher(valor.trim()).matches();
    }

    public static boolean texto(String valor, int min, int max) {
        if (valor == null) {
            return false;
        }
        String t = valor.trim();
        return t.length() >= min && t.length() <= max && TEM_LETRA_OU_NUMERO.matcher(t).matches();
    }

    public static boolean textoOpcional(String valor, int max) {
        if (valor == null || valor.isBlank()) {
            return true;
        }
        return texto(valor, 1, max);
    }

    public static boolean chavePix(String valor) {
        if (valor == null || valor.isBlank()) {
            return true;
        }
        String chave = valor.trim();
        if (chave.length() > PIX_MAX) {
            return false;
        }
        String digits = chave.replaceAll("\\D", "");
        if (digits.length() == 11 && soDigitos(chave)) {
            return true;
        }
        if (digits.length() == 14 && soDigitos(chave)) {
            return true;
        }
        if (WhatsAppUtil.celularBrasileiro(chave)) {
            return true;
        }
        if (chave.contains("@")) {
            return email(chave);
        }
        return UUID_PADRAO.matcher(chave).matches() || EVP_PADRAO.matcher(chave).matches();
    }

    private static boolean soDigitos(String valor) {
        return valor.replaceAll("[.\\-/\\s()]", "").chars().allMatch(Character::isDigit);
    }

    private static boolean cabe(String valor, int min, int max) {
        if (valor == null) {
            return false;
        }
        int n = valor.trim().length();
        return n >= min && n <= max;
    }
}

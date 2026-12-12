package br.com.oficinafacil.common;

import java.util.ArrayList;
import java.util.List;

public final class WhatsAppUtil {

    private WhatsAppUtil() {}

    public static String apenasDigitos(String telefone) {
        if (telefone == null) {
            return "";
        }
        return telefone.split("@", 2)[0].split(":", 2)[0].replaceAll("\\D", "");
    }

    /** DDD + 9 + 8 dígitos. Mesmo aparelho, mesmo valor — com ou sem 55. */
    public static String canonicoNacional(String telefone) {
        String digits = apenasDigitos(telefone);
        if (digits.startsWith("55") && (digits.length() == 12 || digits.length() == 13)) {
            digits = digits.substring(2);
        }
        if (digits.length() == 10 && digits.charAt(2) >= '6' && digits.charAt(2) <= '9') {
            return digits.substring(0, 2) + "9" + digits.substring(2);
        }
        return digits;
    }

    public static String e164Brasil(String telefone) {
        String nacional = canonicoNacional(telefone);
        if (nacional.isBlank()) {
            return "";
        }
        return nacional.startsWith("55") ? nacional : "55" + nacional;
    }

    /** Compatível com cadastros antigos que gravaram o 55. */
    public static String normalizarBrasil(String telefone) {
        return e164Brasil(telefone);
    }

    public static boolean celularBrasileiro(String telefone) {
        String nacional = canonicoNacional(telefone);
        if (nacional.length() != 11 || nacional.charAt(2) != '9') {
            return false;
        }
        int ddd = Integer.parseInt(nacional.substring(0, 2));
        return ddd >= 11 && ddd <= 99;
    }

    public static List<String> variantesParaBusca(String telefone) {
        String nacional = canonicoNacional(telefone);
        List<String> variantes = new ArrayList<>();
        if (nacional.isBlank()) {
            return variantes;
        }
        variantes.add(nacional);
        variantes.add("55" + nacional);
        if (nacional.length() == 11 && nacional.charAt(2) == '9') {
            String semNono = nacional.substring(0, 2) + nacional.substring(3);
            variantes.add(semNono);
            variantes.add("55" + semNono);
        }
        return variantes.stream().distinct().toList();
    }
}

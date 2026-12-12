package br.com.oficinafacil.common;

public final class PlacaUtil {

    private PlacaUtil() {}

    public static String normalizar(String placa) {
        if (placa == null) {
            return "";
        }
        return placa.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
    }

    public static boolean valida(String placa) {
        String p = normalizar(placa);
        return p.matches("^[A-Z]{3}[0-9]{4}$") || p.matches("^[A-Z]{3}[0-9][A-Z][0-9]{2}$");
    }
}
package br.com.oficinafacil.pagamento;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class SegredoWebhook {

    private SegredoWebhook() {
    }

    public static boolean confere(String esperado, String recebido) {
        if (esperado == null || recebido == null || esperado.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                esperado.getBytes(StandardCharsets.UTF_8),
                recebido.getBytes(StandardCharsets.UTF_8));
    }
}

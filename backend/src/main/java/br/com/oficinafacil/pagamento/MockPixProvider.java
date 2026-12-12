package br.com.oficinafacil.pagamento;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.config.PagamentoProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.UUID;

public class MockPixProvider implements PixGatewayProvider {

    private final PagamentoProperties properties;
    private final ObjectMapper objectMapper;

    public MockPixProvider(PagamentoProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public PixCobranca criar(NovaCobrancaPix cobranca) {
        String tx = "mock_" + UUID.randomUUID().toString().replace("-", "");
        String payload = "00020101021226720014br.gov.bcb.pix0136" + tx
                + "5204000053039865406" + cobranca.valor().toPlainString()
                + "5802BR5913Oficina Facil6008Brasilia62070503***6304ABCD";
        return new PixCobranca(tx, qr(payload), payload);
    }

    @Override
    public WebhookPixEvent interpretar(String corpo, String token) {
        exigirToken(token);
        try {
            JsonNode node = objectMapper.readTree(corpo);
            String tx = node.path("gatewayTransactionId").asText("");
            String status = node.path("status").asText("");
            if (tx.isBlank()) {
                throw new AppException(HttpStatus.BAD_REQUEST, "WEBHOOK_INVALIDO", "Webhook sem transação.");
            }
            boolean pago = "PAGO".equalsIgnoreCase(status)
                    || "APPROVED".equalsIgnoreCase(status)
                    || "RECEIVED".equalsIgnoreCase(status);
            return new WebhookPixEvent(tx, pago);
        } catch (AppException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new AppException(HttpStatus.BAD_REQUEST, "WEBHOOK_INVALIDO", "Webhook ilegível.");
        }
    }

    @Override
    public boolean simulacao() {
        return true;
    }

    private void exigirToken(String token) {
        if (!SegredoWebhook.confere(properties.webhook().token(), token)) {
            throw new AppException(HttpStatus.UNAUTHORIZED, "WEBHOOK_INVALIDO", "Webhook recusado.");
        }
    }

    private static String qr(String payload) {
        BufferedImage img = new BufferedImage(280, 280, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 280, 280);
        g.setColor(new Color(28, 25, 23));
        int cell = 10;
        int offset = 15;
        for (int y = 0; y < 25; y++) {
            for (int x = 0; x < 25; x++) {
                boolean finder = (x < 7 && y < 7) || (x > 17 && y < 7) || (x < 7 && y > 17);
                int bit = payload.charAt((x * 3 + y * 7) % payload.length());
                if (finder ? ((x + y) % 2 == 0) : (bit % 2 == 0)) {
                    g.fillRect(offset + x * cell, offset + y * cell, cell - 1, cell - 1);
                }
            }
        }
        g.dispose();
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (IOException ex) {
            throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "QR_INDISPONIVEL", "Não foi possível gerar o QR Code.");
        }
    }
}

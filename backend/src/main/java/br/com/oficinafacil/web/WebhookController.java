package br.com.oficinafacil.web;

import br.com.oficinafacil.pagamento.PixGatewayProvider;
import br.com.oficinafacil.service.AssinaturaService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

@RestController
public class WebhookController {

    private final PixGatewayProvider pixGateway;
    private final AssinaturaService assinaturaService;
    private final ObjectMapper objectMapper;

    public WebhookController(
            PixGatewayProvider pixGateway,
            AssinaturaService assinaturaService,
            ObjectMapper objectMapper) {
        this.pixGateway = pixGateway;
        this.assinaturaService = assinaturaService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/api/webhooks/pix")
    public Map<String, Object> pix(HttpServletRequest request, @RequestBody String corpo) {
        String token = token(request);
        PixGatewayProvider.WebhookPixEvent evento = pixGateway.interpretar(corpo, token);
        boolean processado = evento.pago() && assinaturaService.confirmarPix(evento.gatewayTransactionId());
        return Map.of("recebido", true, "processado", processado);
    }

    @PostMapping("/api/webhooks/google-play")
    public Map<String, Object> googlePlay(HttpServletRequest request, @RequestBody String corpo) {
        pixGateway.interpretar("{\"gatewayTransactionId\":\"ping\",\"status\":\"IGNORADO\"}", token(request));
        JsonNode root = ler(corpo);
        if (root.has("message") && root.path("message").has("data")) {
            String data = root.path("message").path("data").asText();
            String json = new String(Base64.getDecoder().decode(data), StandardCharsets.UTF_8);
            root = ler(json);
            String eventId = requestBodyMessageId(corpo);
            aplicarGoogle(root, eventId);
            return Map.of("recebido", true);
        }
        aplicarGoogle(root, root.path("eventId").asText(""));
        return Map.of("recebido", true);
    }

    private void aplicarGoogle(JsonNode root, String eventId) {
        JsonNode notification = root.path("subscriptionNotification");
        JsonNode origem = notification.isMissingNode() ? root : notification;
        String tipo = origem.path("notificationType").asText("");
        tipo = switch (tipo) {
            case "2" -> "SUBSCRIPTION_RENEWED";
            case "3" -> "SUBSCRIPTION_CANCELED";
            case "13" -> "SUBSCRIPTION_EXPIRED";
            default -> tipo;
        };
        String token = origem.path("purchaseToken").asText("");
        String productId = origem.path("subscriptionId").asText(origem.path("productId").asText(""));
        assinaturaService.processarGoogle(tipo, token, eventId, productId);
    }

    private String requestBodyMessageId(String corpo) {
        return ler(corpo).path("message").path("messageId").asText("");
    }

    private JsonNode ler(String corpo) {
        try {
            return objectMapper.readTree(corpo);
        } catch (Exception ex) {
            return objectMapper.createObjectNode();
        }
    }

    private static String token(HttpServletRequest request) {
        String header = request.getHeader("X-Webhook-Token");
        if (header == null || header.isBlank()) {
            header = request.getHeader("asaas-access-token");
        }
        if (header == null || header.isBlank()) {
            header = request.getParameter("token");
        }
        return header;
    }
}

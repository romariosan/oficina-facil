package br.com.oficinafacil.pagamento;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.config.PagamentoProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.LocalDate;
import java.util.Map;

public class AsaasPixProvider implements PixGatewayProvider {

    private final PagamentoProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient client;

    public AsaasPixProvider(PagamentoProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.client = RestClient.builder()
                .baseUrl(properties.asaas().baseUrl())
                .defaultHeader("access_token", properties.asaas().apiKey() == null ? "" : properties.asaas().apiKey())
                .build();
    }

    @Override
    public PixCobranca criar(NovaCobrancaPix cobranca) {
        if (properties.asaas().apiKey() == null || properties.asaas().apiKey().isBlank()) {
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "GATEWAY_NAO_CONFIGURADO", "Asaas sem chave de API.");
        }
        if (cobranca.documento() == null || cobranca.documento().isBlank()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "DOCUMENTO_OBRIGATORIO",
                    "Informe o CPF ou CNPJ para gerar o Pix no Asaas.");
        }
        try {
            JsonNode cliente = client.post().uri("/v3/customers")
                    .body(Map.of(
                            "name", cobranca.nome(),
                            "email", cobranca.email(),
                            "cpfCnpj", cobranca.documento(),
                            "notificationDisabled", true))
                    .retrieve()
                    .body(JsonNode.class);
            String customerId = cliente.path("id").asText();
            JsonNode pagamento = client.post().uri("/v3/payments")
                    .body(Map.of(
                            "customer", customerId,
                            "billingType", "PIX",
                            "value", cobranca.valor(),
                            "dueDate", LocalDate.now().plusDays(1).toString(),
                            "description", cobranca.descricao(),
                            "externalReference", cobranca.referencia().toString()))
                    .retrieve()
                    .body(JsonNode.class);
            String paymentId = pagamento.path("id").asText();
            JsonNode qr = client.get().uri("/v3/payments/{id}/pixQrCode", paymentId)
                    .retrieve()
                    .body(JsonNode.class);
            return new PixCobranca(paymentId, qr.path("encodedImage").asText(), qr.path("payload").asText());
        } catch (RestClientResponseException ex) {
            throw new AppException(HttpStatus.BAD_GATEWAY, "GATEWAY_RECUSOU", "O Asaas não gerou o Pix. Tente de novo.");
        }
    }

    @Override
    public WebhookPixEvent interpretar(String corpo, String token) {
        if (!SegredoWebhook.confere(properties.webhook().token(), token)) {
            throw new AppException(HttpStatus.UNAUTHORIZED, "WEBHOOK_INVALIDO", "Webhook recusado.");
        }
        try {
            JsonNode root = objectMapper.readTree(corpo);
            String event = root.path("event").asText("");
            JsonNode payment = root.path("payment");
            String tx = payment.path("id").asText(root.path("gatewayTransactionId").asText(""));
            boolean pago = "PAYMENT_RECEIVED".equals(event) || "PAYMENT_CONFIRMED".equals(event)
                    || "PAGO".equalsIgnoreCase(root.path("status").asText(""));
            if (tx.isBlank()) {
                return new WebhookPixEvent("", false);
            }
            return new WebhookPixEvent(tx, pago);
        } catch (Exception ex) {
            throw new AppException(HttpStatus.BAD_REQUEST, "WEBHOOK_INVALIDO", "Webhook ilegível.");
        }
    }

    @Override
    public boolean simulacao() {
        return false;
    }
}

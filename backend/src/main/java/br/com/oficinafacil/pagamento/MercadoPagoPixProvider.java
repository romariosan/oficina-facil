package br.com.oficinafacil.pagamento;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.config.PagamentoProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

public class MercadoPagoPixProvider implements PixGatewayProvider {

    private final PagamentoProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient client;

    public MercadoPagoPixProvider(PagamentoProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.client = RestClient.builder()
                .baseUrl("https://api.mercadopago.com")
                .defaultHeader("Authorization", "Bearer " + (properties.mercadopago().accessToken() == null
                        ? ""
                        : properties.mercadopago().accessToken()))
                .build();
    }

    @Override
    public PixCobranca criar(NovaCobrancaPix cobranca) {
        if (properties.mercadopago().accessToken() == null || properties.mercadopago().accessToken().isBlank()) {
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "GATEWAY_NAO_CONFIGURADO",
                    "Mercado Pago sem access token.");
        }
        try {
            JsonNode pagamento = client.post().uri("/v1/payments")
                    .header("X-Idempotency-Key", cobranca.referencia().toString())
                    .body(Map.of(
                            "transaction_amount", cobranca.valor(),
                            "description", cobranca.descricao(),
                            "payment_method_id", "pix",
                            "external_reference", cobranca.referencia().toString(),
                            "payer", Map.of("email", cobranca.email())))
                    .retrieve()
                    .body(JsonNode.class);
            JsonNode dados = pagamento.path("point_of_interaction").path("transaction_data");
            return new PixCobranca(
                    pagamento.path("id").asText(),
                    dados.path("qr_code_base64").asText(),
                    dados.path("qr_code").asText());
        } catch (RestClientResponseException ex) {
            throw new AppException(HttpStatus.BAD_GATEWAY, "GATEWAY_RECUSOU",
                    "O Mercado Pago não gerou o Pix. Tente de novo.");
        }
    }

    @Override
    public WebhookPixEvent interpretar(String corpo, String token) {
        if (!SegredoWebhook.confere(properties.webhook().token(), token)) {
            throw new AppException(HttpStatus.UNAUTHORIZED, "WEBHOOK_INVALIDO", "Webhook recusado.");
        }
        try {
            JsonNode root = objectMapper.readTree(corpo);
            String id = root.path("data").path("id").asText(root.path("gatewayTransactionId").asText(""));
            if (id.isBlank()) {
                return new WebhookPixEvent("", false);
            }
            if (root.has("status") && !root.has("data")) {
                boolean pago = "PAGO".equalsIgnoreCase(root.path("status").asText())
                        || "approved".equalsIgnoreCase(root.path("status").asText());
                return new WebhookPixEvent(id, pago);
            }
            JsonNode pagamento = client.get().uri("/v1/payments/{id}", id).retrieve().body(JsonNode.class);
            boolean pago = "approved".equalsIgnoreCase(pagamento.path("status").asText());
            return new WebhookPixEvent(id, pago);
        } catch (RestClientResponseException ex) {
            throw new AppException(HttpStatus.BAD_GATEWAY, "GATEWAY_RECUSOU", "Não foi possível consultar o pagamento.");
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AppException(HttpStatus.BAD_REQUEST, "WEBHOOK_INVALIDO", "Webhook ilegível.");
        }
    }

    @Override
    public boolean simulacao() {
        return false;
    }
}

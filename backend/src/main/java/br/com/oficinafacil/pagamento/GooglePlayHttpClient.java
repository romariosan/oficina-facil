package br.com.oficinafacil.pagamento;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.config.PagamentoProperties;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

public class GooglePlayHttpClient implements GooglePlayBillingClient {

    private final PagamentoProperties properties;
    private final RestClient client;

    public GooglePlayHttpClient(PagamentoProperties properties) {
        this.properties = properties;
        this.client = RestClient.builder()
                .baseUrl("https://androidpublisher.googleapis.com")
                .defaultHeader("Authorization", "Bearer " + properties.googlePlay().accessToken())
                .build();
    }

    @Override
    public PlayReceipt validar(String purchaseToken, String productId) {
        try {
            JsonNode node = client.get()
                    .uri("/androidpublisher/v3/applications/{pkg}/purchases/subscriptionsv2/tokens/{token}",
                            properties.googlePlay().packageName(), purchaseToken)
                    .retrieve()
                    .body(JsonNode.class);
            String state = node.path("subscriptionState").asText("");
            boolean ativo = "SUBSCRIPTION_STATE_ACTIVE".equals(state)
                    || "SUBSCRIPTION_STATE_IN_GRACE_PERIOD".equals(state);
            return new PlayReceipt(ativo, productId, purchaseToken);
        } catch (RestClientResponseException ex) {
            throw new AppException(HttpStatus.BAD_GATEWAY, "GOOGLE_PLAY_RECUSOU",
                    "A Google Play não confirmou essa compra.");
        }
    }
}

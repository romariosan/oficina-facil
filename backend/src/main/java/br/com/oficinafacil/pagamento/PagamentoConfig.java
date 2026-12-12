package br.com.oficinafacil.pagamento;

import br.com.oficinafacil.config.PagamentoProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PagamentoConfig {

    @Bean
    @ConditionalOnProperty(prefix = "pagamento.pix", name = "provider", havingValue = "asaas")
    PixGatewayProvider asaasPixProvider(PagamentoProperties properties, ObjectMapper objectMapper) {
        return new AsaasPixProvider(properties, objectMapper);
    }

    @Bean
    @ConditionalOnProperty(prefix = "pagamento.pix", name = "provider", havingValue = "mercadopago")
    PixGatewayProvider mercadoPagoPixProvider(PagamentoProperties properties, ObjectMapper objectMapper) {
        return new MercadoPagoPixProvider(properties, objectMapper);
    }

    @Bean
    @ConditionalOnProperty(prefix = "pagamento.pix", name = "provider", havingValue = "mock", matchIfMissing = true)
    PixGatewayProvider mockPixProvider(PagamentoProperties properties, ObjectMapper objectMapper) {
        return new MockPixProvider(properties, objectMapper);
    }

    @Bean
    GooglePlayBillingClient googlePlayBillingClient(PagamentoProperties properties) {
        String token = properties.googlePlay() == null ? null : properties.googlePlay().accessToken();
        if (token != null && !token.isBlank()) {
            return new GooglePlayHttpClient(properties);
        }
        return new MockGooglePlayClient();
    }
}

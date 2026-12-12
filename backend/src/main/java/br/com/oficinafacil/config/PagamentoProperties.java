package br.com.oficinafacil.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pagamento")
public record PagamentoProperties(Pix pix, Webhook webhook, Asaas asaas, MercadoPago mercadopago, GooglePlay googlePlay) {

    public record Pix(String provider) {}

    public record Webhook(String token) {}

    public record Asaas(String apiKey, String baseUrl) {}

    public record MercadoPago(String accessToken) {}

    public record GooglePlay(String packageName, String accessToken) {}
}

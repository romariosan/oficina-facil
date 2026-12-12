package br.com.oficinafacil.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "whatsapp")
public record WhatsappProperties(String provider, boolean exporCodigoDev, Evolution evolution) {

    public record Evolution(String baseUrl, String instance, String apiKey) {}

    public boolean mock() {
        return provider == null || provider.isBlank() || "mock".equalsIgnoreCase(provider);
    }
}

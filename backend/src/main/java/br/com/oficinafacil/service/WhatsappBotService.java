package br.com.oficinafacil.service;

import br.com.oficinafacil.common.AppException;
import br.com.oficinafacil.common.WhatsAppUtil;
import br.com.oficinafacil.config.WhatsappProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Map;

@Service
public class WhatsappBotService {

    private static final Logger LOG = LoggerFactory.getLogger(WhatsappBotService.class);

    private final WhatsappProperties properties;
    private final RestClient http;

    public WhatsappBotService(WhatsappProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    public void enviarTexto(String whatsapp, String texto) {
        String numero = WhatsAppUtil.e164Brasil(whatsapp);
        if (properties.mock()) {
            LOG.info("WhatsApp mock → {} : {}", numero, texto);
            return;
        }
        WhatsappProperties.Evolution evo = properties.evolution();
        if (evo == null || isBlank(evo.baseUrl()) || isBlank(evo.instance()) || isBlank(evo.apiKey())) {
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "WHATSAPP_NAO_CONFIGURADO",
                    "O envio pelo WhatsApp ainda não está configurado.");
        }
        String url = trimSlash(evo.baseUrl()) + "/message/sendText/" + evo.instance();
        try {
            http.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("apikey", evo.apiKey())
                    .body(Map.of("number", numero, "text", texto))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            LOG.warn("Falha ao enviar WhatsApp para {}: {}", numero, ex.getMessage());
            throw new AppException(HttpStatus.BAD_GATEWAY, "WHATSAPP_FALHOU",
                    "Não deu para mandar o código no WhatsApp. Tente de novo.");
        }
    }

    private static boolean isBlank(String valor) {
        return valor == null || valor.isBlank();
    }

    private static String trimSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}

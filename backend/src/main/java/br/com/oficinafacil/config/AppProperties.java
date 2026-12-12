package br.com.oficinafacil.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cors cors, Upload upload) {

    public record Jwt(String secret, int expirationHours) {}

    public record Cors(List<String> origins) {}

    public record Upload(String dir) {}
}
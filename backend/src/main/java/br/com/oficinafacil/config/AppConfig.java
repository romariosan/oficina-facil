package br.com.oficinafacil.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({AppProperties.class, PagamentoProperties.class, WhatsappProperties.class})
public class AppConfig {}
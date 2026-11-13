package com.harbourhill.holidays.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate roomvistaRestTemplate(RestTemplateBuilder builder, SupplierProperties supplierProperties) {
        Duration timeout = Duration.ofSeconds(supplierProperties.getRoomvista().getTimeoutSeconds());
        return builder
                .rootUri(supplierProperties.getRoomvista().getBaseUrl())
                .defaultHeader("X-Api-Key", supplierProperties.getRoomvista().getApiKey())
                .connectTimeout(timeout)
                .readTimeout(timeout)
                .build();
    }
}

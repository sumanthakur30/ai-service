package com.shopmanagement.aiservice.client;

import java.time.Duration;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class PatientHistoryClient {

    private static final Logger log = LoggerFactory.getLogger(PatientHistoryClient.class);
    private final WebClient webClient;

    public PatientHistoryClient(
            WebClient.Builder builder,
            @Value("${services.order.base-url:http://127.0.0.1:8083}") String base) {
        this.webClient = builder.clone().baseUrl(base).build();
    }

    public Map<String, Object> loadAuthorized(Long customerId) {
        try {
            return webClient.get()
                    .uri(uri -> uri.path("/sales-admin/patients/{id}/clinical-summary")
                            .queryParam("tenantId", com.shopmanagement.aiservice.security.RequestIdFilter.requireTenantId())
                            .build(customerId))
                    .headers(h -> h.addAll(DownstreamHeaders.fromContext()))
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                    .block(Duration.ofSeconds(10));
        } catch (Exception ex) {
            log.warn("Patient summary source failed");
            return Map.of();
        }
    }
}

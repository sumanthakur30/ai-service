package com.shopmanagement.aiservice.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.provider.AiHealth;
import com.shopmanagement.aiservice.provider.AiProvider;
import com.shopmanagement.aiservice.provider.AiProviderRegistry;

@RestController
@RequestMapping("/ai")
public class AiHealthController {

    private final AiProviderRegistry registry;
    private final AiProperties properties;

    public AiHealthController(AiProviderRegistry registry, AiProperties properties) {
        this.registry = registry;
        this.properties = properties;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        AiProvider provider = registry.active();
        AiHealth h = provider.healthCheck();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service", "UP");
        body.put("provider", provider.id());
        body.put("providerStatus", h.providerStatus());
        body.put("model", h.model());
        body.put("modelAvailable", h.modelAvailable());
        body.put("enabled", properties.isEnabled());
        body.put("allowExternalProvider", properties.isAllowExternalProvider());
        body.put("detail", h.detail());
        return body;
    }
}

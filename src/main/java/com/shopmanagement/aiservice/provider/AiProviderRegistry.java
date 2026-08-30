package com.shopmanagement.aiservice.provider;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.exception.AiErrorCode;
import com.shopmanagement.aiservice.exception.AiException;

@Component
public class AiProviderRegistry {

    private final List<AiProvider> providers;
    private final AiProperties properties;

    public AiProviderRegistry(List<AiProvider> providers, AiProperties properties) {
        this.providers = providers;
        this.properties = properties;
    }

    public AiProvider active() {
        String id = properties.getProvider() == null ? "OLLAMA" : properties.getProvider().trim().toUpperCase(Locale.ROOT);
        return providers.stream()
                .filter(p -> id.equalsIgnoreCase(p.id()))
                .findFirst()
                .orElseThrow(() -> new AiException(AiErrorCode.AI_PROVIDER_UNAVAILABLE, "Unknown AI provider: " + id));
    }

    public AiProvider requireLocalForPhi() {
        AiProvider p = active();
        if (!p.local() && !properties.isAllowExternalProvider()) {
            throw new AiException(AiErrorCode.AI_PERMISSION_DENIED,
                    "External AI providers are disabled (AI_ALLOW_EXTERNAL_PROVIDER=false)");
        }
        return p;
    }
}

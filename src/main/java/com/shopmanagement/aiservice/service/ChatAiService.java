package com.shopmanagement.aiservice.service;

import java.time.Instant;
import java.util.Locale;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;

import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.exception.AiErrorCode;
import com.shopmanagement.aiservice.exception.AiException;
import com.shopmanagement.aiservice.prompt.PromptCatalog;
import com.shopmanagement.aiservice.provider.AiGenerateRequest;
import com.shopmanagement.aiservice.provider.AiProvider;
import com.shopmanagement.aiservice.provider.AiProviderRegistry;
import com.shopmanagement.aiservice.security.RequestIdFilter;

@Service
public class ChatAiService {

    public record ChatRequest(String message, boolean stream) {}

    public static class ChatResponse {
        public String reply;
        public boolean draftOnly = true;
        public String disclaimer = "Informational only. Confirm in SugamFlow screens.";
    }

    private final FeatureGate featureGate;
    private final AiProviderRegistry registry;
    private final AiProperties properties;
    private final PromptCatalog prompts;
    private final AiAuditService auditService;

    public ChatAiService(
            FeatureGate featureGate,
            AiProviderRegistry registry,
            AiProperties properties,
            PromptCatalog prompts,
            AiAuditService auditService) {
        this.featureGate = featureGate;
        this.registry = registry;
        this.properties = properties;
        this.prompts = prompts;
        this.auditService = auditService;
    }

    public ChatResponse chat(ChatRequest request) {
        featureGate.requireChat();
        denyFinancialIfReception(request.message());
        Instant start = Instant.now();
        AiProvider provider = registry.active();
        String version = prompts.version("general-assistant");
        try {
            var gen = provider.generate(new AiGenerateRequest(
                    prompts.chatAssistant(RequestIdFilter.getRole()),
                    request.message(),
                    false,
                    0.3,
                    600));
            ChatResponse res = new ChatResponse();
            res.reply = gen.text();
            auditService.record("chat", provider.id(), properties.getModel(), version, start, "OK", null, gen.tokenUsage(), "chat");
            return res;
        } catch (Exception ex) {
            auditService.recordFailure("chat", provider.id(), properties.getModel(), version, start, ex, "chat");
            if (ex instanceof RuntimeException re) {
                throw re;
            }
            throw new AiException(AiErrorCode.AI_INVALID_RESPONSE, "Chat failed");
        }
    }

    public void stream(ChatRequest request, Consumer<String> chunk) {
        featureGate.requireChat();
        denyFinancialIfReception(request.message());
        AiProvider provider = registry.active();
        provider.stream(new AiGenerateRequest(
                prompts.chatAssistant(RequestIdFilter.getRole()),
                request.message(),
                false,
                0.3,
                600), chunk);
    }

    private static void denyFinancialIfReception(String message) {
        String role = RequestIdFilter.getRole();
        if (role == null || message == null) {
            return;
        }
        String r = role.toUpperCase(Locale.ROOT);
        boolean reception = r.contains("RECEPTION") || r.contains("FRONT");
        if (!reception || RequestIdFilter.isPrivileged()) {
            return;
        }
        String m = message.toLowerCase(Locale.ROOT);
        if (m.contains("revenue") || m.contains("profit") || m.contains("pnl") || m.contains("owner dashboard")) {
            throw new AiException(AiErrorCode.AI_PERMISSION_DENIED, "Reception cannot access owner financial data");
        }
    }
}

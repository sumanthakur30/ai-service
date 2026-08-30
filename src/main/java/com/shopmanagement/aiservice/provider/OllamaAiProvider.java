package com.shopmanagement.aiservice.provider;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.exception.AiErrorCode;
import com.shopmanagement.aiservice.exception.AiException;

@Component
public class OllamaAiProvider implements AiProvider {

    private static final Logger log = LoggerFactory.getLogger(OllamaAiProvider.class);

    private final WebClient webClient;
    private final AiProperties properties;
    private final String baseUrl;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public OllamaAiProvider(
            WebClient.Builder builder,
            AiProperties properties,
            ObjectProvider<CircuitBreakerFactory<?, ?>> circuitBreakerFactory,
            @Value("${ollama.base-url:http://127.0.0.1:11434}") String baseUrl) {
        this.properties = properties;
        this.circuitBreakerFactory = circuitBreakerFactory.getIfAvailable();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.webClient = builder.clone().baseUrl(this.baseUrl).build();
    }

    @Override
    public String id() {
        return "OLLAMA";
    }

    @Override
    public boolean local() {
        return true;
    }

    @Override
    public AiGenerateResponse generate(AiGenerateRequest request) {
        Duration timeout = Duration.ofMillis(properties.getTimeoutMs());
        Map<String, Object> body = Map.of(
                "model", properties.getModel(),
                "stream", false,
                "format", request.jsonMode() ? "json" : "",
                "options", Map.of(
                        "temperature", request.temperature() != null ? request.temperature() : properties.getTemperature(),
                        "num_predict", request.maxTokens() != null ? request.maxTokens() : properties.getMaxOutputTokens()),
                "messages", List.of(
                        Map.of("role", "system", "content", request.systemPrompt() == null ? "" : request.systemPrompt()),
                        Map.of("role", "user", "content", request.userPrompt() == null ? "" : request.userPrompt())));
        try {
            Map<String, Object> res = callOllama(body, request.jsonMode(), timeout);
            String text = extractMessage(res);
            return new AiGenerateResponse(text, null, properties.getModel());
        } catch (WebClientRequestException ex) {
            log.warn("Ollama unreachable");
            throw new AiException(AiErrorCode.AI_PROVIDER_UNAVAILABLE, "Ollama is unavailable", ex);
        } catch (WebClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new AiException(AiErrorCode.AI_MODEL_NOT_AVAILABLE, "Model not pulled: " + properties.getModel());
            }
            throw new AiException(AiErrorCode.AI_PROVIDER_UNAVAILABLE, "Ollama rejected the request");
        } catch (AiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AiException(AiErrorCode.AI_TIMEOUT, "AI timed out", ex);
        }
    }

    private Map<String, Object> callOllama(Map<String, Object> body, boolean jsonMode, Duration timeout) {
        java.util.function.Supplier<Map<String, Object>> call = () -> webClient.post()
                .uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(sanitizeFormat(body, jsonMode))
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                .block(timeout);
        if (circuitBreakerFactory == null) {
            return call.get();
        }
        return circuitBreakerFactory.create("ollama").run(call, ex -> {
            throw new AiException(AiErrorCode.AI_PROVIDER_UNAVAILABLE, "Ollama circuit open or failed", ex);
        });
    }

    @Override
    public AiHealth healthCheck() {
        try {
            Map<String, Object> tags = webClient.get()
                    .uri("/api/tags")
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {})
                    .block(Duration.ofSeconds(5));
            boolean modelOk = modelListed(tags, properties.getModel());
            return new AiHealth(modelOk ? "UP" : "DEGRADED", properties.getModel(), modelOk,
                    modelOk ? "ok" : "model not listed — run ollama pull " + properties.getModel());
        } catch (Exception ex) {
            return new AiHealth("DOWN", properties.getModel(), false, "Ollama unreachable");
        }
    }

    private static Object sanitizeFormat(Map<String, Object> body, boolean jsonMode) {
        if (jsonMode) {
            return body;
        }
        return Map.of(
                "model", body.get("model"),
                "stream", false,
                "options", body.get("options"),
                "messages", body.get("messages"));
    }

    @SuppressWarnings("unchecked")
    private static String extractMessage(Map<String, Object> res) {
        if (res == null) {
            return "";
        }
        Object msg = res.get("message");
        if (msg instanceof Map<?, ?> m) {
            Object c = m.get("content");
            return c != null ? c.toString() : "";
        }
        Object resp = res.get("response");
        return resp != null ? resp.toString() : "";
    }

    @SuppressWarnings("unchecked")
    private static boolean modelListed(Map<String, Object> tags, String model) {
        if (tags == null || model == null) {
            return false;
        }
        Object models = tags.get("models");
        if (!(models instanceof List<?> list)) {
            return false;
        }
        for (Object item : list) {
            if (item instanceof Map<?, ?> m) {
                Object name = m.get("name");
                if (name != null && name.toString().startsWith(model)) {
                    return true;
                }
            }
        }
        return false;
    }
}

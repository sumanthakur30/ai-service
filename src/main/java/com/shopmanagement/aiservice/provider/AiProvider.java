package com.shopmanagement.aiservice.provider;

import java.util.function.Consumer;

/**
 * LLM adapter. Business modules must not import Ollama types.
 */
public interface AiProvider {

    String id();

    boolean local();

    AiGenerateResponse generate(AiGenerateRequest request);

    default <T> T generateStructured(AiGenerateRequest request, Class<T> type, StructuredJsonParser parser) {
        return parser.parse(generate(request).text(), type);
    }

    default void stream(AiGenerateRequest request, Consumer<String> chunk) {
        AiGenerateResponse r = generate(request);
        if (r.text() != null && !r.text().isBlank()) {
            chunk.accept(r.text());
        }
    }

    AiHealth healthCheck();
}

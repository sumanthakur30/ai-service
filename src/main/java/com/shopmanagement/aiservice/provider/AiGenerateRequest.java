package com.shopmanagement.aiservice.provider;

public record AiGenerateRequest(
        String systemPrompt,
        String userPrompt,
        boolean jsonMode,
        Double temperature,
        Integer maxTokens) {
}

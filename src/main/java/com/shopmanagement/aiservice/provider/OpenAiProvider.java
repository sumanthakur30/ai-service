package com.shopmanagement.aiservice.provider;

import org.springframework.stereotype.Component;

import com.shopmanagement.aiservice.exception.AiErrorCode;
import com.shopmanagement.aiservice.exception.AiException;

/** Stub — implement when AI_ALLOW_EXTERNAL_PROVIDER=true and API keys are configured. */
@Component
public class OpenAiProvider implements AiProvider {

    @Override
    public String id() {
        return "OPENAI";
    }

    @Override
    public boolean local() {
        return false;
    }

    @Override
    public AiGenerateResponse generate(AiGenerateRequest request) {
        throw new AiException(AiErrorCode.AI_PROVIDER_UNAVAILABLE, "OpenAI provider is not configured");
    }

    @Override
    public AiHealth healthCheck() {
        return new AiHealth("DOWN", "openai", false, "not configured");
    }
}

package com.shopmanagement.aiservice.provider;

public record AiGenerateResponse(String text, Integer tokenUsage, String model) {
}

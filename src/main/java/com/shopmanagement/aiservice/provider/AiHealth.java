package com.shopmanagement.aiservice.provider;

public record AiHealth(String providerStatus, String model, boolean modelAvailable, String detail) {
}

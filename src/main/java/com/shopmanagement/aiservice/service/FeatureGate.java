package com.shopmanagement.aiservice.service;

import org.springframework.stereotype.Component;

import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.exception.AiErrorCode;
import com.shopmanagement.aiservice.exception.AiException;

@Component
public class FeatureGate {

    private final AiProperties properties;

    public FeatureGate(AiProperties properties) {
        this.properties = properties;
    }

    public void requireEnabled() {
        if (!properties.isEnabled()) {
            throw new AiException(AiErrorCode.AI_DISABLED, "AI is disabled");
        }
    }

    public void requireVoice() {
        requireEnabled();
        if (!properties.getFeatures().isVoicePrescription()) {
            throw new AiException(AiErrorCode.AI_FEATURE_DISABLED, "Voice prescription AI is disabled");
        }
    }

    public void requireSummary() {
        requireEnabled();
        if (!properties.getFeatures().isPatientSummary()) {
            throw new AiException(AiErrorCode.AI_FEATURE_DISABLED, "Patient summary AI is disabled");
        }
    }

    public void requireLab() {
        requireEnabled();
        if (!properties.getFeatures().isLabReport()) {
            throw new AiException(AiErrorCode.AI_FEATURE_DISABLED, "Lab report AI is disabled");
        }
    }

    public void requireChat() {
        requireEnabled();
        if (!properties.getFeatures().isChat()) {
            throw new AiException(AiErrorCode.AI_FEATURE_DISABLED, "AI chat is disabled");
        }
    }

    public void requirePurchaseBillOcr() {
        requireEnabled();
        if (!properties.getFeatures().isPurchaseBillOcr()) {
            throw new AiException(
                    AiErrorCode.AI_FEATURE_DISABLED,
                    "AI feature is not included in your current subscription. Please upgrade your plan to use AI Purchase Bill OCR.");
        }
    }

    public void requireProductMatching() {
        requireEnabled();
        if (!properties.getFeatures().isProductMatching()) {
            throw new AiException(
                    AiErrorCode.AI_FEATURE_DISABLED,
                    "AI Product Matching is not included in your current subscription.");
        }
    }
}

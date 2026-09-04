package com.shopmanagement.aiservice.service;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.dto.MedicineNormalizeDtos.NormalizeRequest;
import com.shopmanagement.aiservice.dto.MedicineNormalizeDtos.NormalizeResponse;
import com.shopmanagement.aiservice.prompt.PromptCatalog;
import com.shopmanagement.aiservice.provider.AiGenerateRequest;
import com.shopmanagement.aiservice.provider.AiProvider;
import com.shopmanagement.aiservice.provider.AiProviderRegistry;
import com.shopmanagement.aiservice.provider.StructuredJsonParser;

@Service
public class MedicineNormalizeService {

    private static final long CACHE_TTL_MS = 24L * 60L * 60L * 1000L;

    private final FeatureGate featureGate;
    private final AiProviderRegistry registry;
    private final AiProperties properties;
    private final PromptCatalog prompts;
    private final StructuredJsonParser jsonParser;
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public MedicineNormalizeService(
            FeatureGate featureGate,
            AiProviderRegistry registry,
            AiProperties properties,
            PromptCatalog prompts,
            StructuredJsonParser jsonParser) {
        this.featureGate = featureGate;
        this.registry = registry;
        this.properties = properties;
        this.prompts = prompts;
        this.jsonParser = jsonParser;
    }

    public NormalizeResponse normalize(NormalizeRequest request) {
        featureGate.requireEnabled();
        String input = request == null || request.inputName() == null ? "" : request.inputName().trim();
        if (input.length() < 2) {
            NormalizeResponse empty = new NormalizeResponse();
            empty.inputName = input;
            empty.confidence = 0.0;
            empty.model = properties.getModel();
            return empty;
        }
        String cacheKey = input.toLowerCase(Locale.ROOT);
        CacheEntry cached = cache.get(cacheKey);
        if (cached != null && Instant.now().toEpochMilli() - cached.atMs < CACHE_TTL_MS) {
            NormalizeResponse copy = copy(cached.value);
            copy.cached = true;
            return copy;
        }

        AiProvider provider = registry.requireLocalForPhi();
        NormalizeResponse parsed = jsonParser.parse(
                provider.generate(new AiGenerateRequest(
                        prompts.medicineNormalization(),
                        "Identify and normalize this medicine name only:\n" + input,
                        true,
                        0.0,
                        400)).text(),
                NormalizeResponse.class);
        if (parsed == null) {
            parsed = new NormalizeResponse();
        }
        parsed.inputName = input;
        parsed.model = provider.id() + "/" + properties.getModel();
        parsed.cached = false;
        if (parsed.confidence == null) {
            parsed.confidence = 0.0;
        }
        if (parsed.confidence < 0) {
            parsed.confidence = 0.0;
        }
        if (parsed.confidence > 1) {
            parsed.confidence = 1.0;
        }
        cache.put(cacheKey, new CacheEntry(copy(parsed), Instant.now().toEpochMilli()));
        return parsed;
    }

    private static NormalizeResponse copy(NormalizeResponse src) {
        NormalizeResponse copy = new NormalizeResponse();
        copy.inputName = src.inputName;
        copy.normalizedName = src.normalizedName;
        copy.brandName = src.brandName;
        copy.genericName = src.genericName;
        copy.strength = src.strength;
        copy.dosageForm = src.dosageForm;
        copy.manufacturer = src.manufacturer;
        copy.category = src.category;
        copy.confidence = src.confidence;
        copy.model = src.model;
        copy.cached = src.cached;
        return copy;
    }

    private record CacheEntry(NormalizeResponse value, long atMs) {}
}

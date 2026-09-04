package com.shopmanagement.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.dto.MedicineNormalizeDtos.NormalizeRequest;
import com.shopmanagement.aiservice.prompt.PromptCatalog;
import com.shopmanagement.aiservice.provider.AiGenerateResponse;
import com.shopmanagement.aiservice.provider.AiProvider;
import com.shopmanagement.aiservice.provider.AiProviderRegistry;
import com.shopmanagement.aiservice.provider.StructuredJsonParser;

class MedicineNormalizeServiceTest {

    @Test
    void cachesSuccessfulResolution() {
        AiProperties properties = new AiProperties();
        FeatureGate gate = new FeatureGate(properties);
        AiProvider provider = mock(AiProvider.class);
        when(provider.id()).thenReturn("OLLAMA");
        when(provider.generate(any())).thenReturn(new AiGenerateResponse("""
                {"inputName":"dolo 650","normalizedName":"Dolo 650","brandName":"Dolo",
                "genericName":"Paracetamol","strength":"650 mg","dosageForm":"TABLET",
                "manufacturer":null,"category":"ANALGESIC_ANTIPYRETIC","confidence":0.93}
                """, null, "qwen3:8b"));
        AiProviderRegistry registry = mock(AiProviderRegistry.class);
        when(registry.requireLocalForPhi()).thenReturn(provider);

        MedicineNormalizeService service = new MedicineNormalizeService(
                gate, registry, properties, new PromptCatalog(), new StructuredJsonParser(new ObjectMapper()));

        var first = service.normalize(new NormalizeRequest("Dolo 650"));
        var second = service.normalize(new NormalizeRequest("dolo 650"));

        assertEquals("Dolo 650", first.normalizedName);
        assertEquals(0.93, first.confidence);
        assertTrue(second.cached);
        verify(provider, times(1)).generate(any());
    }
}

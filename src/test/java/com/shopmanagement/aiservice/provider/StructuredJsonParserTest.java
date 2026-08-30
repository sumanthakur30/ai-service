package com.shopmanagement.aiservice.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.LlmDraft;
import com.shopmanagement.aiservice.exception.AiException;

class StructuredJsonParserTest {

    private final StructuredJsonParser parser = new StructuredJsonParser(new ObjectMapper());

    @Test
    void extractsJsonFromMarkdownFence() {
        LlmDraft d = parser.parse("Here\n```json\n{\"symptoms\":[\"Fever\"]}\n```", LlmDraft.class);
        assertEquals("Fever", d.symptoms.get(0));
    }

    @Test
    void invalidJsonThrows() {
        assertThrows(AiException.class, () -> parser.parse("not-json", LlmDraft.class));
    }
}

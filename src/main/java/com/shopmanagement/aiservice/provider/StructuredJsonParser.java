package com.shopmanagement.aiservice.provider;

import java.util.function.Function;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmanagement.aiservice.exception.AiErrorCode;
import com.shopmanagement.aiservice.exception.AiException;

@Component
public class StructuredJsonParser {

    private final ObjectMapper objectMapper;

    public StructuredJsonParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public <T> T parse(String raw, Class<T> type) {
        return parse(raw, type, null);
    }

    public <T> T parse(String raw, Class<T> type, Function<String, String> repair) {
        try {
            return objectMapper.readValue(extractJson(raw), type);
        } catch (Exception first) {
            if (repair == null) {
                throw new AiException(AiErrorCode.AI_INVALID_RESPONSE, "Malformed AI JSON");
            }
            try {
                return objectMapper.readValue(extractJson(repair.apply(raw)), type);
            } catch (Exception second) {
                throw new AiException(AiErrorCode.AI_INVALID_RESPONSE, "Malformed AI JSON after repair");
            }
        }
    }

    public static String extractJson(String raw) {
        if (raw == null) {
            return "{}";
        }
        String t = raw.trim();
        int obj = t.indexOf('{');
        int arr = t.indexOf('[');
        int start = obj >= 0 && (arr < 0 || obj < arr) ? obj : arr;
        if (start < 0) {
            return t;
        }
        int endObj = t.lastIndexOf('}');
        int endArr = t.lastIndexOf(']');
        int end = Math.max(endObj, endArr);
        return end > start ? t.substring(start, end + 1) : t.substring(start);
    }
}

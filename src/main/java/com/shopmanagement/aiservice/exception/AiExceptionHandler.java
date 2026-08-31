package com.shopmanagement.aiservice.exception;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(AiExceptionHandler.class);

    @ExceptionHandler(AiException.class)
    public ResponseEntity<Map<String, String>> handleAi(AiException ex) {
        log.warn("AI request failed code={} msg={}", ex.getCode(), mask(ex.getMessage()));
        HttpStatus status = switch (ex.getCode()) {
            case AI_PERMISSION_DENIED -> HttpStatus.FORBIDDEN;
            case AI_FEATURE_DISABLED, AI_DISABLED -> HttpStatus.SERVICE_UNAVAILABLE;
            case AI_USAGE_LIMIT -> HttpStatus.TOO_MANY_REQUESTS;
            case AI_UNSUPPORTED_DOCUMENT -> HttpStatus.BAD_REQUEST;
            case AI_TIMEOUT, AI_PROVIDER_UNAVAILABLE, AI_MODEL_NOT_AVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case AI_CONTEXT_TOO_LARGE -> HttpStatus.PAYLOAD_TOO_LARGE;
            default -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return ResponseEntity.status(status).body(Map.of(
                "error", ex.getCode().name(),
                "message", safeMessage(ex),
                "disclaimer", MedicalSafety.DISCLAIMER));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleOther(Exception ex) {
        log.error("Unhandled AI error: {}", ex.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "AI_INVALID_RESPONSE",
                "message", "AI request failed. Continue without AI — existing workflows are unchanged.",
                "disclaimer", MedicalSafety.DISCLAIMER));
    }

    private static String safeMessage(AiException ex) {
        String m = ex.getMessage();
        if (m == null || m.isBlank()) {
            return ex.getCode().name();
        }
        return m.length() > 240 ? m.substring(0, 240) : m;
    }

    private static String mask(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replaceAll("(?i)(patient|name|phone|mobile|rx|prescription)[^,]{0,40}", "[redacted]");
    }
}

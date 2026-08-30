package com.shopmanagement.aiservice.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;

import org.springframework.stereotype.Service;

import com.shopmanagement.aiservice.exception.AiException;
import com.shopmanagement.aiservice.model.AiAudit;
import com.shopmanagement.aiservice.repository.AiAuditRepository;
import com.shopmanagement.aiservice.security.RequestIdFilter;

@Service
public class AiAuditService {

    private final AiAuditRepository repository;

    public AiAuditService(AiAuditRepository repository) {
        this.repository = repository;
    }

    public void record(String feature, String provider, String model, String promptVersion,
            Instant start, String status, String errorCode, Integer tokens, String requestHashSource) {
        AiAudit row = new AiAudit();
        row.setShopId(RequestIdFilter.getShopId());
        row.setUserId(RequestIdFilter.getUsername());
        row.setRole(RequestIdFilter.getRole());
        row.setFeature(feature);
        row.setProvider(provider);
        row.setModel(model);
        row.setPromptVersion(promptVersion);
        row.setRequestTimestamp(start);
        Instant end = Instant.now();
        row.setResponseTimestamp(end);
        row.setDurationMs(ChronoUnit.MILLIS.between(start, end));
        row.setStatus(status);
        row.setErrorCode(errorCode);
        row.setTokenUsage(tokens);
        row.setRequestHash(sha256(requestHashSource));
        repository.save(row);
    }

    public void recordFailure(String feature, String provider, String model, String promptVersion,
            Instant start, Exception ex, String requestHashSource) {
        String code = ex instanceof AiException a ? a.getCode().name() : "AI_INVALID_RESPONSE";
        record(feature, provider, model, promptVersion, start, "FAILED", code, null, requestHashSource);
    }

    private static String sha256(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (Exception ex) {
            return null;
        }
    }
}

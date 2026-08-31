package com.shopmanagement.aiservice.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmanagement.aiservice.client.PatientHistoryClient;
import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.exception.MedicalSafety;
import com.shopmanagement.aiservice.prompt.PromptCatalog;
import com.shopmanagement.aiservice.provider.AiGenerateRequest;
import com.shopmanagement.aiservice.provider.AiProvider;
import com.shopmanagement.aiservice.provider.AiProviderRegistry;
import com.shopmanagement.aiservice.provider.StructuredJsonParser;

@Service
public class SummaryAiService {

    public record PatientSummaryRequest(Long patientId, Long customerId) {}

    public static class PatientSummaryResponse {
        public List<String> confirmedFacts = List.of();
        public List<String> interpretation = List.of();
        public String disclaimer = MedicalSafety.DISCLAIMER;
        public boolean draftOnly = true;
    }

    public static class LabSummaryRequest {
        public String reportText;
        public Map<String, Object> values;
    }

    public static class LabSummaryResponse {
        public String summary;
        public List<String> abnormalValues = List.of();
        public List<String> criticalValues = List.of();
        public String disclaimer = MedicalSafety.LAB_DISCLAIMER;
        public boolean draftOnly = true;
    }

    public record IpdNoteRequest(String kind, String factsText) {}

    public static class IpdNoteResponse {
        public String draft = "";
        public String disclaimer = MedicalSafety.DISCLAIMER;
        public boolean draftOnly = true;
    }

    private final FeatureGate featureGate;
    private final AiProviderRegistry registry;
    private final AiProperties properties;
    private final PromptCatalog prompts;
    private final StructuredJsonParser jsonParser;
    private final PatientHistoryClient historyClient;
    private final AiAuditService auditService;
    private final ObjectMapper objectMapper;

    public SummaryAiService(
            FeatureGate featureGate,
            AiProviderRegistry registry,
            AiProperties properties,
            PromptCatalog prompts,
            StructuredJsonParser jsonParser,
            PatientHistoryClient historyClient,
            AiAuditService auditService,
            ObjectMapper objectMapper) {
        this.featureGate = featureGate;
        this.registry = registry;
        this.properties = properties;
        this.prompts = prompts;
        this.jsonParser = jsonParser;
        this.historyClient = historyClient;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public PatientSummaryResponse patientSummary(PatientSummaryRequest request) {
        featureGate.requireSummary();
        Instant start = Instant.now();
        AiProvider provider = registry.requireLocalForPhi();
        String version = prompts.version("patient-summary");
        Long id = request.customerId() != null ? request.customerId() : request.patientId();
        Map<String, Object> facts = id == null ? Map.of() : historyClient.loadAuthorized(id);
        try {
            String payload = objectMapper.writeValueAsString(facts == null ? Map.of() : facts);
            var gen = provider.generate(new AiGenerateRequest(prompts.patientSummary(), payload, true, 0.1, 1024));
            PatientSummaryResponse res = jsonParser.parse(gen.text(), PatientSummaryResponse.class);
            res.disclaimer = MedicalSafety.DISCLAIMER;
            res.draftOnly = true;
            auditService.record("patient.summary", provider.id(), properties.getModel(), version, start, "OK", null, null, "patient:" + id);
            return res;
        } catch (Exception ex) {
            auditService.recordFailure("patient.summary", provider.id(), properties.getModel(), version, start, ex, "patient");
            if (ex instanceof RuntimeException re) {
                throw re;
            }
            throw new IllegalStateException(ex);
        }
    }

    public LabSummaryResponse labSummary(LabSummaryRequest request) {
        featureGate.requireLab();
        Instant start = Instant.now();
        AiProvider provider = registry.requireLocalForPhi();
        String version = prompts.version("lab-report");
        try {
            String payload = request.reportText != null ? request.reportText : objectMapper.writeValueAsString(request.values);
            var gen = provider.generate(new AiGenerateRequest(prompts.labReport(), payload, true, 0.1, 800));
            LabSummaryResponse res = jsonParser.parse(gen.text(), LabSummaryResponse.class);
            res.disclaimer = MedicalSafety.LAB_DISCLAIMER;
            res.draftOnly = true;
            auditService.record("lab.summary", provider.id(), properties.getModel(), version, start, "OK", null, null, "lab");
            return res;
        } catch (Exception ex) {
            auditService.recordFailure("lab.summary", provider.id(), properties.getModel(), version, start, ex, "lab");
            if (ex instanceof RuntimeException re) {
                throw re;
            }
            throw new IllegalStateException(ex);
        }
    }

    public IpdNoteResponse ipdNote(IpdNoteRequest request) {
        featureGate.requireSummary();
        Instant start = Instant.now();
        AiProvider provider = registry.requireLocalForPhi();
        String version = prompts.version("ipd-note");
        String kind = request.kind() == null || request.kind().isBlank() ? "ROUND" : request.kind().trim().toUpperCase();
        if (!kind.equals("DISCHARGE") && !kind.equals("ROUND")) {
            kind = "ROUND";
        }
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "kind", kind,
                    "facts", request.factsText() == null ? "" : request.factsText()));
            var gen = provider.generate(new AiGenerateRequest(prompts.ipdNote(), payload, true, 0.1, 800));
            IpdNoteResponse res = jsonParser.parse(gen.text(), IpdNoteResponse.class);
            if (res == null) {
                res = new IpdNoteResponse();
            }
            if (res.draft == null) {
                res.draft = "";
            }
            res.disclaimer = MedicalSafety.DISCLAIMER;
            res.draftOnly = true;
            auditService.record("ipd.note", provider.id(), properties.getModel(), version, start, "OK", null, null, kind);
            return res;
        } catch (Exception ex) {
            auditService.recordFailure("ipd.note", provider.id(), properties.getModel(), version, start, ex, kind);
            if (ex instanceof RuntimeException re) {
                throw re;
            }
            throw new IllegalStateException(ex);
        }
    }
}

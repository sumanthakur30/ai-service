package com.shopmanagement.aiservice.service;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;

import com.shopmanagement.aiservice.client.LabCatalogClient;
import com.shopmanagement.aiservice.client.ProductCatalogClient;
import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.CatalogMatch;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.LabLine;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.LlmDraft;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.MedicineLine;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.ParseRequest;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.ParseResponse;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.ValidateResponse;
import com.shopmanagement.aiservice.exception.AiException;
import com.shopmanagement.aiservice.matching.CatalogMatcher;
import com.shopmanagement.aiservice.matching.SpokenNormalizer;
import com.shopmanagement.aiservice.prompt.PromptCatalog;
import com.shopmanagement.aiservice.provider.AiGenerateRequest;
import com.shopmanagement.aiservice.provider.AiGenerateResponse;
import com.shopmanagement.aiservice.provider.AiProvider;
import com.shopmanagement.aiservice.provider.AiProviderRegistry;
import com.shopmanagement.aiservice.provider.StructuredJsonParser;
import com.shopmanagement.aiservice.security.RequestIdFilter;

@Service
public class PrescriptionAiService {

    private final FeatureGate featureGate;
    private final AiProviderRegistry registry;
    private final AiProperties properties;
    private final PromptCatalog prompts;
    private final StructuredJsonParser jsonParser;
    private final ProductCatalogClient productCatalogClient;
    private final LabCatalogClient labCatalogClient;
    private final PrescriptionValidationService validationService;
    private final AiAuditService auditService;

    public PrescriptionAiService(
            FeatureGate featureGate,
            AiProviderRegistry registry,
            AiProperties properties,
            PromptCatalog prompts,
            StructuredJsonParser jsonParser,
            ProductCatalogClient productCatalogClient,
            LabCatalogClient labCatalogClient,
            PrescriptionValidationService validationService,
            AiAuditService auditService) {
        this.featureGate = featureGate;
        this.registry = registry;
        this.properties = properties;
        this.prompts = prompts;
        this.jsonParser = jsonParser;
        this.productCatalogClient = productCatalogClient;
        this.labCatalogClient = labCatalogClient;
        this.validationService = validationService;
        this.auditService = auditService;
    }

    public ParseResponse parse(ParseRequest request) {
        featureGate.requireVoice();
        rejectForeignShop(request.shopId);
        Instant start = Instant.now();
        AiProvider provider = registry.requireLocalForPhi();
        String version = prompts.version("prescription-extraction");
        String hashSrc = SpokenNormalizer.normalize(request.text);
        try {
            LlmDraft draft = extract(provider, prompts.prescriptionExtraction(), request.text);
            ParseResponse res = toResponse(draft, provider, version);
            attachCatalogMatches(res);
            auditService.record("prescription.parse", provider.id(), properties.getModel(), version, start, "OK", null, null, hashSrc);
            return res;
        } catch (Exception ex) {
            auditService.recordFailure("prescription.parse", provider.id(), properties.getModel(), version, start, ex, hashSrc);
            throw wrap(ex);
        }
    }

    public ParseResponse improve(ParseRequest request) {
        featureGate.requireVoice();
        rejectForeignShop(request.shopId);
        Instant start = Instant.now();
        AiProvider provider = registry.requireLocalForPhi();
        String version = prompts.version("prescription-extraction");
        try {
            LlmDraft draft = extract(provider, prompts.prescriptionImprove(), request.text);
            ParseResponse res = toResponse(draft, provider, version);
            attachCatalogMatches(res);
            auditService.record("prescription.improve", provider.id(), properties.getModel(), version, start, "OK", null, null, "improve");
            return res;
        } catch (Exception ex) {
            auditService.recordFailure("prescription.improve", provider.id(), properties.getModel(), version, start, ex, "improve");
            throw wrap(ex);
        }
    }

    public ValidateResponse validate(LlmDraft draft) {
        featureGate.requireVoice();
        return validationService.validate(draft);
    }

    private LlmDraft extract(AiProvider provider, String system, String text) {
        AiGenerateRequest req = new AiGenerateRequest(system, text, true, properties.getTemperature(), properties.getMaxOutputTokens());
        AiGenerateResponse first = provider.generate(req);
        try {
            return jsonParser.parse(first.text(), LlmDraft.class);
        } catch (AiException ex) {
            AiGenerateRequest repair = new AiGenerateRequest(
                    prompts.jsonRepair(), first.text(), true, 0.0, properties.getMaxOutputTokens());
            return jsonParser.parse(provider.generate(repair).text(), LlmDraft.class);
        }
    }

    private ParseResponse toResponse(LlmDraft draft, AiProvider provider, String version) {
        ParseResponse res = new ParseResponse();
        res.draftOnly = true;
        res.autoSaved = false;
        res.symptoms = draft.symptoms;
        res.diagnosis = draft.diagnosis;
        res.medicines = draft.medicines;
        res.labTests = draft.labTests;
        res.followUp = draft.followUp;
        res.advice = draft.advice;
        res.warnings = draft.warnings;
        res.promptVersion = version;
        res.provider = provider.id();
        res.model = properties.getModel();
        return res;
    }

    private void attachCatalogMatches(ParseResponse res) {
        double threshold = properties.getMatchConfidenceThreshold();
        if (res.medicines != null) {
            for (MedicineLine m : res.medicines) {
                String spoken = m.spokenMedicine != null ? m.spokenMedicine : m.medicineName;
                m.spokenMedicine = spoken;
                List<CatalogMatch> matches = CatalogMatcher.rank(
                        spoken, productCatalogClient.searchMedicines(SpokenNormalizer.normalize(spoken), 8), threshold, 5);
                m.matchedProducts = matches;
                m.matchStatus = CatalogMatcher.status(matches, threshold);
                m.requireManualSelection = !"exact".equals(m.matchStatus);
            }
        }
        if (res.labTests != null) {
            for (LabLine t : res.labTests) {
                String spoken = t.spokenTest != null ? t.spokenTest : t.testName;
                t.spokenTest = spoken;
                List<CatalogMatch> matches = CatalogMatcher.rank(
                        spoken, labCatalogClient.searchTests(SpokenNormalizer.normalize(spoken), 8), threshold, 5);
                t.matchedTests = matches;
                t.matchStatus = CatalogMatcher.status(matches, threshold);
                t.requireManualSelection = !"exact".equals(t.matchStatus);
            }
        }
    }

    private static void rejectForeignShop(String bodyShopId) {
        if (bodyShopId == null || bodyShopId.isBlank()) {
            return;
        }
        String ctx = RequestIdFilter.requireShopId();
        if (!ctx.equalsIgnoreCase(bodyShopId.trim())) {
            throw new com.shopmanagement.aiservice.exception.AiException(
                    com.shopmanagement.aiservice.exception.AiErrorCode.AI_PERMISSION_DENIED,
                    "shopId in body does not match authenticated shop");
        }
    }

    private static RuntimeException wrap(Exception ex) {
        if (ex instanceof RuntimeException re) {
            return re;
        }
        return new com.shopmanagement.aiservice.exception.AiException(
                com.shopmanagement.aiservice.exception.AiErrorCode.AI_INVALID_RESPONSE, "AI failed");
    }
}

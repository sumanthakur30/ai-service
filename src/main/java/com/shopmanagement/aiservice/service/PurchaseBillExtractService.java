package com.shopmanagement.aiservice.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.shopmanagement.aiservice.capability.AiCapabilityCode;
import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.ExtractResponse;
import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.Line;
import com.shopmanagement.aiservice.exception.AiErrorCode;
import com.shopmanagement.aiservice.exception.AiException;
import com.shopmanagement.aiservice.prompt.PromptCatalog;
import com.shopmanagement.aiservice.provider.AiGenerateRequest;
import com.shopmanagement.aiservice.provider.AiGenerateResponse;
import com.shopmanagement.aiservice.provider.AiProviderRegistry;
import com.shopmanagement.aiservice.provider.StructuredJsonParser;
import com.shopmanagement.aiservice.security.RequestIdFilter;

@Service
public class PurchaseBillExtractService {

    private static final Logger log = LoggerFactory.getLogger(PurchaseBillExtractService.class);
    private static final Set<String> ALLOWED = Set.of(
            "application/pdf", "image/jpeg", "image/jpg", "image/png", "text/plain");
    private static final double LOW_CONFIDENCE = 0.7d;

    private final FeatureGate featureGate;
    private final AiUsageService usageService;
    private final AiAuditService auditService;
    private final AiProperties properties;
    private final PromptCatalog prompts;
    private final AiProviderRegistry providers;
    private final StructuredJsonParser jsonParser;

    public PurchaseBillExtractService(
            FeatureGate featureGate,
            AiUsageService usageService,
            AiAuditService auditService,
            AiProperties properties,
            PromptCatalog prompts,
            AiProviderRegistry providers,
            StructuredJsonParser jsonParser) {
        this.featureGate = featureGate;
        this.usageService = usageService;
        this.auditService = auditService;
        this.properties = properties;
        this.prompts = prompts;
        this.providers = providers;
        this.jsonParser = jsonParser;
    }

    public ExtractResponse analyze(MultipartFile file) {
        featureGate.requirePurchaseBillOcr();
        usageService.requireAvailable(AiCapabilityCode.PURCHASE_BILL_OCR);
        RequestIdFilter.requireShopId();
        Instant start = Instant.now();
        String provider = properties.getProvider();
        String model = properties.getModel();
        String promptVersion = prompts.version("purchase-bill-extraction");
        try {
            validateFile(file);
            String text = readText(file);
            ExtractResponse result = PurchaseBillStructuredParser.parse(text);
            if (result.lines.isEmpty() && text != null && !text.isBlank()) {
                result = tryLlm(text, result);
            }
            markReviewFields(result);
            boolean usable = (result.lines != null && !result.lines.isEmpty())
                    || (result.supplierName != null && !result.supplierName.isBlank())
                    || (result.invoiceNumber != null && !result.invoiceNumber.isBlank());
            if (usable) {
                auditService.record(
                        AiCapabilityCode.PURCHASE_BILL_OCR,
                        provider,
                        model,
                        promptVersion,
                        start,
                        "SUCCESS",
                        null,
                        1,
                        hashSource(file));
                result.usageRecorded = true;
            } else {
                auditService.recordFailure(
                        AiCapabilityCode.PURCHASE_BILL_OCR,
                        provider,
                        model,
                        promptVersion,
                        start,
                        new AiException(AiErrorCode.AI_INVALID_RESPONSE, "No structured fields extracted"),
                        hashSource(file));
                result.status = "NEEDS_REVIEW";
                result.reviewRequired.add("AI could not extract a usable purchase bill. Inventory was not changed.");
            }
            return result;
        } catch (AiException ex) {
            if (ex.getCode() != AiErrorCode.AI_USAGE_LIMIT && ex.getCode() != AiErrorCode.AI_FEATURE_DISABLED) {
                auditService.recordFailure(
                        AiCapabilityCode.PURCHASE_BILL_OCR,
                        provider,
                        model,
                        promptVersion,
                        start,
                        ex,
                        hashSource(file));
            }
            throw ex;
        } catch (Exception ex) {
            auditService.recordFailure(
                    AiCapabilityCode.PURCHASE_BILL_OCR,
                    provider,
                    model,
                    promptVersion,
                    start,
                    ex,
                    hashSource(file));
            throw new AiException(
                    AiErrorCode.AI_PROVIDER_UNAVAILABLE,
                    "AI service is temporarily unavailable. Your inventory has not been changed. Please try again later.",
                    ex);
        }
    }

    private ExtractResponse tryLlm(String text, ExtractResponse fallback) {
        try {
            AiGenerateResponse generated = providers.active().generate(new AiGenerateRequest(
                    prompts.purchaseBillExtraction(),
                    text.length() > 8000 ? text.substring(0, 8000) : text,
                    true,
                    properties.getTemperature(),
                    properties.getMaxOutputTokens()));
            ExtractResponse llm = jsonParser.parse(generated.text(), ExtractResponse.class);
            if (llm == null) {
                return fallback;
            }
            llm.engine = properties.getProvider();
            llm.status = "EXTRACTED";
            llm.rawTextPreview = PurchaseBillStructuredParser.preview(text);
            llm.capability = AiCapabilityCode.PURCHASE_BILL_OCR;
            if (llm.overallConfidence == null) {
                llm.overallConfidence = llm.lines == null || llm.lines.isEmpty() ? 0.45d : 0.8d;
            }
            return llm;
        } catch (Exception ex) {
            log.info("Purchase-bill LLM enrich skipped: {}", ex.getClass().getSimpleName());
            return fallback;
        }
    }

    private void markReviewFields(ExtractResponse result) {
        if (result.supplierNameConfidence != null && result.supplierNameConfidence < LOW_CONFIDENCE) {
            result.reviewRequired.add("Supplier Name");
        }
        if (result.lines == null) {
            return;
        }
        for (Line line : result.lines) {
            if (line.productNameConfidence != null && line.productNameConfidence < LOW_CONFIDENCE) {
                result.reviewRequired.add("Product on line " + line.lineNo);
            }
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AiException(AiErrorCode.AI_UNSUPPORTED_DOCUMENT, "Upload a JPG, PNG, PDF, or text purchase bill.");
        }
        if (file.getSize() > properties.getMaxDocumentBytes()) {
            throw new AiException(AiErrorCode.AI_UNSUPPORTED_DOCUMENT, "File is too large for AI Purchase Bill OCR.");
        }
        String ct = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        String name = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";
        boolean ok = ALLOWED.contains(ct)
                || name.endsWith(".pdf")
                || name.endsWith(".png")
                || name.endsWith(".jpg")
                || name.endsWith(".jpeg")
                || name.endsWith(".txt");
        if (!ok) {
            throw new AiException(AiErrorCode.AI_UNSUPPORTED_DOCUMENT, "Unsupported document type. Use JPG, JPEG, PNG, PDF, or TXT.");
        }
    }

    private String readText(MultipartFile file) throws IOException {
        String ct = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        String name = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";
        byte[] bytes = file.getBytes();
        if (ct.contains("pdf") || name.endsWith(".pdf")) {
            try (PDDocument doc = Loader.loadPDF(bytes)) {
                String text = new PDFTextStripper().getText(doc);
                return text != null ? text : "";
            } catch (Exception ex) {
                throw new AiException(AiErrorCode.AI_UNSUPPORTED_DOCUMENT, "Could not read PDF text. Try a clearer scan or a text-based PDF.");
            }
        }
        String asText = new String(bytes, StandardCharsets.UTF_8);
        if (ct.startsWith("text/") || name.endsWith(".txt") || asText.contains("LINE:") || asText.contains("SUPPLIER:")) {
            return asText;
        }
        return asText;
    }

    private static String hashSource(MultipartFile file) {
        if (file == null) {
            return "empty";
        }
        return (file.getOriginalFilename() == null ? "bill" : file.getOriginalFilename()) + ":" + file.getSize();
    }
}

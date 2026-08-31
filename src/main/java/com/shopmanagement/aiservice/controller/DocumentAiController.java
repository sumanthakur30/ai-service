package com.shopmanagement.aiservice.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.shopmanagement.aiservice.capability.AiCapabilityCode;
import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.ExtractResponse;
import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.ProductMatchHint;
import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.UsageSnapshot;
import com.shopmanagement.aiservice.service.AiUsageService;
import com.shopmanagement.aiservice.service.ProductMatchingAssistService;
import com.shopmanagement.aiservice.service.PurchaseBillExtractService;

@RestController
@RequestMapping("/ai")
public class DocumentAiController {

    private final PurchaseBillExtractService extractService;
    private final ProductMatchingAssistService matchingAssistService;
    private final AiUsageService usageService;
    private final AiProperties properties;

    public DocumentAiController(
            PurchaseBillExtractService extractService,
            ProductMatchingAssistService matchingAssistService,
            AiUsageService usageService,
            AiProperties properties) {
        this.extractService = extractService;
        this.matchingAssistService = matchingAssistService;
        this.usageService = usageService;
        this.properties = properties;
    }

    @GetMapping("/capabilities")
    public Map<String, Object> capabilities() {
        return Map.of(
                "capabilities", List.of(
                        cap(AiCapabilityCode.PURCHASE_BILL_OCR, "AI Purchase Bill OCR", properties.getFeatures().isPurchaseBillOcr()),
                        cap(AiCapabilityCode.PRODUCT_MATCHING, "AI Product Matching", properties.getFeatures().isProductMatching()),
                        cap(AiCapabilityCode.VOICE_PRESCRIPTION, "AI Voice Prescription", properties.getFeatures().isVoicePrescription()),
                        cap(AiCapabilityCode.PRESCRIPTION_ASSISTANT, "AI Prescription Assistant", properties.getFeatures().isVoicePrescription()),
                        cap(AiCapabilityCode.DOCUMENT_EXTRACTION, "AI Document Extraction", properties.getFeatures().isPurchaseBillOcr()),
                        cap(AiCapabilityCode.CHAT, "AI Assistant", properties.getFeatures().isChat())),
                "note", "Entitlement and plan limits are owned by Subscription / shop effective-config. This list is the AI platform catalog.");
    }

    @GetMapping("/usage")
    public UsageSnapshot usage(@RequestParam(value = "feature", required = false) String feature) {
        return usageService.snapshot(feature);
    }

    @PostMapping(value = "/documents/purchase-bill/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ExtractResponse analyzePurchaseBill(@RequestPart("file") MultipartFile file) {
        return extractService.analyze(file);
    }

    @GetMapping("/documents/product-match")
    public List<ProductMatchHint> productMatch(@RequestParam("q") String q) {
        return matchingAssistService.suggest(q);
    }

    private static Map<String, Object> cap(String code, String name, boolean enabled) {
        return Map.of("code", code, "name", name, "runtimeEnabled", enabled);
    }
}

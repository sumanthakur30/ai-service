package com.shopmanagement.aiservice.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.CatalogMatch;
import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.ProductMatchHint;

@Service
public class ProductMatchingAssistService {

    private final FeatureGate featureGate;
    private final CatalogSearchService catalogSearchService;
    private final AiProperties properties;

    public ProductMatchingAssistService(
            FeatureGate featureGate, CatalogSearchService catalogSearchService, AiProperties properties) {
        this.featureGate = featureGate;
        this.catalogSearchService = catalogSearchService;
        this.properties = properties;
    }

    public List<ProductMatchHint> suggest(String query) {
        featureGate.requireProductMatching();
        if (query == null || query.isBlank()) {
            return List.of();
        }
        List<CatalogMatch> matches = catalogSearchService.medicines(query.trim());
        double threshold = properties.getMatchConfidenceThreshold();
        return matches.stream()
                .map(m -> {
                    ProductMatchHint hint = new ProductMatchHint();
                    hint.productId = m.productId;
                    hint.productName = m.name;
                    hint.matchConfidence = m.confidence;
                    return hint;
                })
                .filter(h -> h.matchConfidence == null || h.matchConfidence >= threshold * 0.7)
                .limit(5)
                .toList();
    }
}

package com.shopmanagement.aiservice.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.shopmanagement.aiservice.client.LabCatalogClient;
import com.shopmanagement.aiservice.client.ProductCatalogClient;
import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.CatalogMatch;
import com.shopmanagement.aiservice.matching.CatalogMatcher;
import com.shopmanagement.aiservice.matching.SpokenNormalizer;

@Service
public class CatalogSearchService {

    private final ProductCatalogClient products;
    private final LabCatalogClient labs;
    private final AiProperties properties;

    public CatalogSearchService(ProductCatalogClient products, LabCatalogClient labs, AiProperties properties) {
        this.products = products;
        this.labs = labs;
        this.properties = properties;
    }

    public List<CatalogMatch> medicines(String q) {
        String n = SpokenNormalizer.normalize(q);
        return CatalogMatcher.rank(n, products.searchMedicines(n, 12), properties.getMatchConfidenceThreshold(), 10);
    }

    public List<CatalogMatch> labTests(String q) {
        String n = SpokenNormalizer.normalize(q);
        return CatalogMatcher.rank(n, labs.searchTests(n, 12), properties.getMatchConfidenceThreshold(), 10);
    }
}

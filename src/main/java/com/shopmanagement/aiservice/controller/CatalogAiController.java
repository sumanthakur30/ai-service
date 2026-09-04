package com.shopmanagement.aiservice.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.shopmanagement.aiservice.dto.MedicineNormalizeDtos.NormalizeRequest;
import com.shopmanagement.aiservice.dto.MedicineNormalizeDtos.NormalizeResponse;
import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.CatalogMatch;
import com.shopmanagement.aiservice.service.CatalogSearchService;
import com.shopmanagement.aiservice.service.MedicineNormalizeService;

@RestController
@RequestMapping("/ai")
public class CatalogAiController {

    private final CatalogSearchService searchService;
    private final MedicineNormalizeService normalizeService;

    public CatalogAiController(CatalogSearchService searchService, MedicineNormalizeService normalizeService) {
        this.searchService = searchService;
        this.normalizeService = normalizeService;
    }

    @GetMapping("/medicine/search")
    public List<CatalogMatch> medicines(@RequestParam("q") String q) {
        return searchService.medicines(q);
    }

    @GetMapping("/lab-test/search")
    public List<CatalogMatch> labTests(@RequestParam("q") String q) {
        return searchService.labTests(q);
    }

    @PostMapping("/medicine/normalize")
    public NormalizeResponse normalize(@RequestBody NormalizeRequest request) {
        return normalizeService.normalize(request);
    }
}

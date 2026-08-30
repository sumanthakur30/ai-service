package com.shopmanagement.aiservice.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.CatalogMatch;
import com.shopmanagement.aiservice.service.CatalogSearchService;

@RestController
@RequestMapping("/ai")
public class CatalogAiController {

    private final CatalogSearchService searchService;

    public CatalogAiController(CatalogSearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/medicine/search")
    public List<CatalogMatch> medicines(@RequestParam("q") String q) {
        return searchService.medicines(q);
    }

    @GetMapping("/lab-test/search")
    public List<CatalogMatch> labTests(@RequestParam("q") String q) {
        return searchService.labTests(q);
    }
}

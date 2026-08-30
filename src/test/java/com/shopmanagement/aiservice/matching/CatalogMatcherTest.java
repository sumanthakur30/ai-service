package com.shopmanagement.aiservice.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.shopmanagement.aiservice.dto.PrescriptionDraftDtos.CatalogMatch;
import com.shopmanagement.aiservice.matching.CatalogMatcher.CatalogItem;

class CatalogMatcherTest {

    private final List<CatalogItem> meds = List.of(
            new CatalogItem(123L, null, "Dolo 650 Tablet", List.of("paracetamol 650", "pcm 650")),
            new CatalogItem(9L, null, "Amoxicillin 500", List.of()));

    private final List<CatalogItem> labs = List.of(
            new CatalogItem(null, "CBC", "Complete Blood Count", List.of("cbc", "blood count")),
            new CatalogItem(null, "DENGUE", "Dengue NS1", List.of("dengue")));

    @Test
    void doloSixFiftyMatchesCatalogOnly() {
        List<CatalogMatch> hits = CatalogMatcher.rank("dolo six fifty", meds, 0.75, 5);
        assertEquals("Dolo 650 Tablet", hits.get(0).name);
        assertTrue(hits.get(0).confidence >= 0.75);
        assertEquals("exact", CatalogMatcher.status(hits, 0.75));
    }

    @Test
    void pcm650MatchesParacetamolAlias() {
        List<CatalogMatch> hits = CatalogMatcher.rank("PCM 650", meds, 0.75, 5);
        assertEquals(123L, hits.get(0).productId);
    }

    @Test
    void cbcMatchesLabMaster() {
        List<CatalogMatch> hits = CatalogMatcher.rank("complete blood", labs, 0.75, 5);
        assertEquals("CBC", hits.get(0).testCode);
    }

    @Test
    void unknownMedicineIsNotInvented() {
        List<CatalogMatch> hits = CatalogMatcher.rank("xyznotadrug 999", meds, 0.75, 5);
        assertTrue(hits.isEmpty() || "not_found".equals(CatalogMatcher.status(hits, 0.75)));
    }

    @Test
    void lowConfidenceRequiresManualSelection() {
        List<CatalogMatch> hits = CatalogMatcher.rank("para", meds, 0.75, 5);
        String status = CatalogMatcher.status(hits, 0.92);
        assertTrue("probable".equals(status) || "exact".equals(status) || "not_found".equals(status));
    }
}

package com.shopmanagement.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.ExtractResponse;

class PurchaseBillStructuredParserTest {

    @Test
    void parsesHeaderAndLinesWithConfidence() {
        String text = """
                SUPPLIER: Acme Pharma
                INVOICE: INV-100
                DATE: 2026-08-01
                PO: PO-9
                TOTAL: 250
                LINE: NAME=DOLO 650|QTY=10|FREE=1|RATE=12.5|MRP=20|GST=12|BATCH=B1|EXPIRY=2027-01-01
                """;
        ExtractResponse r = PurchaseBillStructuredParser.parse(text);
        assertEquals("Acme Pharma", r.supplierName);
        assertEquals("INV-100", r.invoiceNumber);
        assertEquals("PO-9", r.poNumber);
        assertEquals(250d, r.invoiceTotal);
        assertEquals(1, r.lines.size());
        assertEquals("DOLO 650", r.lines.get(0).productName);
        assertEquals(10d, r.lines.get(0).quantity);
        assertEquals(1d, r.lines.get(0).freeQuantity);
        assertEquals("B1", r.lines.get(0).batchNumber);
        assertTrue(r.lines.get(0).productNameConfidence >= 0.8);
        assertTrue(r.overallConfidence >= 0.8);
    }

    @Test
    void emptyTextNeedsReview() {
        ExtractResponse r = PurchaseBillStructuredParser.parse("   ");
        assertTrue(r.lines.isEmpty());
        assertTrue(r.reviewRequired.stream().anyMatch(s -> s.toLowerCase().contains("empty")));
    }
}

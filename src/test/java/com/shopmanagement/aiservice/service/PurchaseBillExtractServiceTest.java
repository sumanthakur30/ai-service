package com.shopmanagement.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.shopmanagement.aiservice.capability.AiCapabilityCode;
import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.ExtractResponse;
import com.shopmanagement.aiservice.exception.AiErrorCode;
import com.shopmanagement.aiservice.exception.AiException;
import com.shopmanagement.aiservice.prompt.PromptCatalog;
import com.shopmanagement.aiservice.provider.AiProviderRegistry;
import com.shopmanagement.aiservice.provider.StructuredJsonParser;
import com.shopmanagement.aiservice.security.RequestIdFilter;

@ExtendWith(MockitoExtension.class)
class PurchaseBillExtractServiceTest {

    @Mock
    private AiUsageService usageService;
    @Mock
    private AiAuditService auditService;
    @Mock
    private AiProviderRegistry providers;
    @Mock
    private StructuredJsonParser jsonParser;

    private FeatureGate featureGate;
    private AiProperties properties;
    private PurchaseBillExtractService service;

    @BeforeEach
    void setUp() throws Exception {
        shopTl().set("SHOP-A");
        properties = new AiProperties();
        featureGate = new FeatureGate(properties);
        service = new PurchaseBillExtractService(
                featureGate,
                usageService,
                auditService,
                properties,
                new PromptCatalog(),
                providers,
                jsonParser);
    }

    @AfterEach
    void tearDown() throws Exception {
        shopTl().remove();
    }

    @Test
    void structuredBillSucceedsAndRecordsUsage() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "bill.txt",
                "text/plain",
                "SUPPLIER: Acme\nLINE: NAME=Widget|QTY=2|COST=5\n".getBytes());
        ExtractResponse r = service.analyze(file);
        assertEquals("Acme", r.supplierName);
        assertEquals(1, r.lines.size());
        assertTrue(r.usageRecorded);
        verify(auditService)
                .record(
                        eq(AiCapabilityCode.PURCHASE_BILL_OCR),
                        any(),
                        any(),
                        any(),
                        any(),
                        eq("SUCCESS"),
                        any(),
                        eq(1),
                        any());
        verify(providers, never()).active();
    }

    @Test
    void disabledFeatureDoesNotCallProvider() {
        properties.getFeatures().setPurchaseBillOcr(false);
        MockMultipartFile file = new MockMultipartFile("file", "bill.txt", "text/plain", "x".getBytes());
        AiException ex = assertThrows(AiException.class, () -> service.analyze(file));
        assertEquals(AiErrorCode.AI_FEATURE_DISABLED, ex.getCode());
        verify(usageService, never()).requireAvailable(any());
        verify(providers, never()).active();
    }

    @Test
    void unsupportedTypeRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "bill.exe", "application/octet-stream", new byte[] {1, 2});
        AiException ex = assertThrows(AiException.class, () -> service.analyze(file));
        assertEquals(AiErrorCode.AI_UNSUPPORTED_DOCUMENT, ex.getCode());
        verify(auditService).recordFailure(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void failedExtractDoesNotRecordSuccess() {
        when(providers.active()).thenThrow(new IllegalStateException("llm-offline"));
        MockMultipartFile file = new MockMultipartFile("file", "blank.txt", "text/plain", "hello world".getBytes());
        ExtractResponse r = service.analyze(file);
        assertFalse(r.usageRecorded);
        verify(auditService).recordFailure(any(), any(), any(), any(), any(), any(), any());
    }

    @SuppressWarnings("unchecked")
    private static ThreadLocal<String> shopTl() throws Exception {
        Field shop = RequestIdFilter.class.getDeclaredField("shopId");
        shop.setAccessible(true);
        return (ThreadLocal<String>) shop.get(null);
    }
}

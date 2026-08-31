package com.shopmanagement.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.shopmanagement.aiservice.capability.AiCapabilityCode;
import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.exception.AiErrorCode;
import com.shopmanagement.aiservice.exception.AiException;
import com.shopmanagement.aiservice.repository.AiAuditRepository;
import com.shopmanagement.aiservice.security.RequestIdFilter;

@ExtendWith(MockitoExtension.class)
class AiUsageServiceTest {

    @Mock
    private AiAuditRepository repository;

    private AiUsageService usageService;

    @BeforeEach
    void setUp() throws Exception {
        shopTl().set("SHOP-A");
        AiProperties props = new AiProperties();
        props.getLimits().setPurchaseBillOcrMonthly(2);
        usageService = new AiUsageService(repository, props);
    }

    @AfterEach
    void tearDown() throws Exception {
        shopTl().remove();
    }

    @Test
    void allowsWhenUnderLimit() {
        when(repository.countByShopIdAndFeatureAndStatusAndRequestTimestampGreaterThanEqual(
                        eq("SHOP-A"), eq(AiCapabilityCode.PURCHASE_BILL_OCR), eq("SUCCESS"), any()))
                .thenReturn(1L);
        usageService.requireAvailable(AiCapabilityCode.PURCHASE_BILL_OCR);
        assertEquals(1, usageService.snapshot(AiCapabilityCode.PURCHASE_BILL_OCR).used);
        assertTrue(usageService.snapshot(AiCapabilityCode.PURCHASE_BILL_OCR).allowed);
    }

    @Test
    void blocksWhenMonthlyExhausted() {
        when(repository.countByShopIdAndFeatureAndStatusAndRequestTimestampGreaterThanEqual(
                        eq("SHOP-A"), eq(AiCapabilityCode.PURCHASE_BILL_OCR), eq("SUCCESS"), any()))
                .thenReturn(2L);
        AiException ex = assertThrows(
                AiException.class, () -> usageService.requireAvailable(AiCapabilityCode.PURCHASE_BILL_OCR));
        assertEquals(AiErrorCode.AI_USAGE_LIMIT, ex.getCode());
        assertTrue(ex.getMessage().contains("2 of 2"));
    }

    @SuppressWarnings("unchecked")
    private static ThreadLocal<String> shopTl() throws Exception {
        Field shop = RequestIdFilter.class.getDeclaredField("shopId");
        shop.setAccessible(true);
        return (ThreadLocal<String>) shop.get(null);
    }
}

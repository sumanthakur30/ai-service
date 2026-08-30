package com.shopmanagement.aiservice.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.shopmanagement.aiservice.service.PrescriptionAiService;

class TenantIsolationTest {

    @AfterEach
    void clear() throws Exception {
        shopTl().remove();
    }

    @Test
    void polyShopCannotParseAsPathShop() throws Exception {
        shopTl().set("POLY-DEMO-01");
        Method reject = PrescriptionAiService.class.getDeclaredMethod("rejectForeignShop", String.class);
        reject.setAccessible(true);
        assertThrows(Exception.class, () -> reject.invoke(null, "PATH-DEMO-01"));
        assertDoesNotThrow(() -> reject.invoke(null, "POLY-DEMO-01"));
        assertDoesNotThrow(() -> reject.invoke(null, (String) null));
    }

    @SuppressWarnings("unchecked")
    private static ThreadLocal<String> shopTl() throws Exception {
        Field shop = RequestIdFilter.class.getDeclaredField("shopId");
        shop.setAccessible(true);
        return (ThreadLocal<String>) shop.get(null);
    }
}

package com.shopmanagement.aiservice.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;

import com.shopmanagement.aiservice.capability.AiCapabilityCode;
import com.shopmanagement.aiservice.config.AiProperties;
import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.UsageSnapshot;
import com.shopmanagement.aiservice.exception.AiErrorCode;
import com.shopmanagement.aiservice.exception.AiException;
import com.shopmanagement.aiservice.repository.AiAuditRepository;
import com.shopmanagement.aiservice.security.RequestIdFilter;

/**
 * Usage against {@code ai_audit} SUCCESS rows. Failed technical requests are not billed.
 * Monthly/daily caps come from Super Admin / ops config ({@code ai.limits.*}), not hard-coded plans.
 */
@Service
public class AiUsageService {

    private final AiAuditRepository repository;
    private final AiProperties properties;

    public AiUsageService(AiAuditRepository repository, AiProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    public UsageSnapshot snapshot(String featureCode) {
        String shopId = RequestIdFilter.requireShopId();
        String feature = featureCode == null || featureCode.isBlank()
                ? AiCapabilityCode.PURCHASE_BILL_OCR
                : featureCode.trim();
        Instant monthStart = LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        long used = repository.countByShopIdAndFeatureAndStatusAndRequestTimestampGreaterThanEqual(
                shopId, feature, "SUCCESS", monthStart);
        Long monthly = monthlyLimit(feature);
        long remaining = monthly == null ? Long.MAX_VALUE : Math.max(0, monthly - used);
        UsageSnapshot snap = new UsageSnapshot();
        snap.shopId = shopId;
        snap.featureCode = feature;
        snap.used = used;
        snap.monthlyLimit = monthly;
        snap.remaining = remaining;
        snap.allowed = monthly == null || used < monthly;
        snap.period = "MONTH";
        return snap;
    }

    public void requireAvailable(String featureCode) {
        UsageSnapshot snap = snapshot(featureCode);
        if (!snap.allowed) {
            long limit = snap.monthlyLimit == null ? 0 : snap.monthlyLimit;
            throw new AiException(
                    AiErrorCode.AI_USAGE_LIMIT,
                    "Monthly AI limit reached. You have used "
                            + snap.used
                            + " of "
                            + limit
                            + " available AI document uploads. Please upgrade your subscription or wait until your usage resets.");
        }
        long daily = dailyLimit(featureCode);
        if (daily > 0) {
            Instant dayStart = Instant.now().truncatedTo(ChronoUnit.DAYS);
            long usedToday = repository.countByShopIdAndFeatureAndStatusAndRequestTimestampGreaterThanEqual(
                    RequestIdFilter.requireShopId(), snap.featureCode, "SUCCESS", dayStart);
            if (usedToday >= daily) {
                throw new AiException(
                        AiErrorCode.AI_USAGE_LIMIT,
                        "Daily AI limit reached. You have used "
                                + usedToday
                                + " of "
                                + daily
                                + " available AI document uploads today.");
            }
        }
    }

    private Long monthlyLimit(String feature) {
        if (AiCapabilityCode.PURCHASE_BILL_OCR.equals(feature)
                || AiCapabilityCode.DOCUMENT_EXTRACTION.equals(feature)) {
            long v = properties.getLimits().getPurchaseBillOcrMonthly();
            return v < 0 ? null : v;
        }
        return null;
    }

    private long dailyLimit(String feature) {
        if (AiCapabilityCode.PURCHASE_BILL_OCR.equals(feature)) {
            return Math.max(0, properties.getLimits().getPurchaseBillOcrDaily());
        }
        return 0;
    }
}

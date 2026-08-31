package com.shopmanagement.aiservice.dto.document;

import java.util.ArrayList;
import java.util.List;

public final class PurchaseBillExtractDtos {

    private PurchaseBillExtractDtos() {}

    public static class FieldConfidence {
        public String value;
        public Double confidence;
    }

    public static class Line {
        public int lineNo;
        public String productName;
        public Double productNameConfidence;
        public String batchNumber;
        public String expiryDate;
        public Double quantity;
        public Double freeQuantity;
        public Double purchaseRate;
        public Double mrp;
        public Double discount;
        public Double gstPercent;
        public Double taxableAmount;
        public Double lineTotal;
        public String supplierSku;
        public String barcode;
        public String hsn;
        public String uom;
        public List<ProductMatchHint> suggestedProducts = new ArrayList<>();
    }

    public static class ProductMatchHint {
        public Long productId;
        public String productName;
        public Double matchConfidence;
    }

    public static class ExtractResponse {
        public String capability = "AI_PURCHASE_BILL_OCR";
        public String engine;
        public String status;
        public String rawTextPreview;
        public Double overallConfidence;
        public String supplierName;
        public Double supplierNameConfidence;
        public String invoiceNumber;
        public String invoiceDate;
        public String poNumber;
        public Double invoiceTotal;
        public List<Line> lines = new ArrayList<>();
        public List<String> reviewRequired = new ArrayList<>();
        public String usageFeature = "AI_PURCHASE_BILL_OCR";
        public boolean usageRecorded;
    }

    public static class UsageSnapshot {
        public String shopId;
        public String featureCode;
        public long used;
        public Long monthlyLimit;
        public long remaining;
        public boolean allowed;
        public String period;
    }
}

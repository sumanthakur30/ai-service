package com.shopmanagement.aiservice.service;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.ExtractResponse;
import com.shopmanagement.aiservice.dto.document.PurchaseBillExtractDtos.Line;

/**
 * Deterministic LINE:/header parser shared with stock stub format so tests and local uploads
 * work without an LLM. LLM output is merged on top when available.
 */
public final class PurchaseBillStructuredParser {

    private static final Pattern LINE_PATTERN = Pattern.compile("^LINE:\\s*(.+)$", Pattern.CASE_INSENSITIVE);

    private PurchaseBillStructuredParser() {}

    public static ExtractResponse parse(String text) {
        ExtractResponse result = new ExtractResponse();
        result.engine = "STRUCTURED_TEXT";
        result.rawTextPreview = preview(text);
        result.overallConfidence = 0.4d;
        result.status = "EXTRACTED";
        if (text == null || text.isBlank()) {
            result.reviewRequired.add("Document text was empty — verify all fields.");
            return result;
        }
        int lineNo = 0;
        for (String rawLine : text.split("\\R")) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (startsWith(line, "SUPPLIER:")) {
                result.supplierName = valueAfter(line, "SUPPLIER:");
                result.supplierNameConfidence = 0.9d;
            } else if (startsWith(line, "INVOICE:") || startsWith(line, "INVOICE_NUMBER:")) {
                result.invoiceNumber = valueAfter(line, line.contains("INVOICE_NUMBER") ? "INVOICE_NUMBER:" : "INVOICE:");
            } else if (startsWith(line, "DATE:") || startsWith(line, "INVOICE_DATE:")) {
                result.invoiceDate = valueAfter(line, line.toUpperCase(Locale.ROOT).startsWith("INVOICE_DATE")
                        ? "INVOICE_DATE:"
                        : "DATE:");
            } else if (startsWith(line, "PO:") || startsWith(line, "PO_NUMBER:")) {
                result.poNumber = valueAfter(line, line.toUpperCase(Locale.ROOT).startsWith("PO_NUMBER") ? "PO_NUMBER:" : "PO:");
            } else if (startsWith(line, "TOTAL:") || startsWith(line, "INVOICE_TOTAL:")) {
                result.invoiceTotal = parseDouble(valueAfter(line, line.contains("INVOICE_TOTAL") ? "INVOICE_TOTAL:" : "TOTAL:"));
            } else {
                Matcher m = LINE_PATTERN.matcher(line);
                if (m.matches()) {
                    lineNo++;
                    result.lines.add(parseLine(lineNo, m.group(1)));
                }
            }
        }
        if (!result.lines.isEmpty()) {
            result.overallConfidence = 0.9d;
        } else {
            result.reviewRequired.add("No line items extracted — user verification required.");
        }
        if (result.supplierName == null || result.supplierName.isBlank()) {
            result.reviewRequired.add("Supplier name");
        }
        return result;
    }

    private static Line parseLine(int lineNo, String body) {
        Line line = new Line();
        line.lineNo = lineNo;
        for (String part : body.split("\\|")) {
            String[] kv = part.split("=", 2);
            if (kv.length != 2) {
                continue;
            }
            String key = kv[0].trim().toUpperCase(Locale.ROOT);
            String val = kv[1].trim();
            switch (key) {
                case "SKU", "SUPPLIERSKU" -> line.supplierSku = val;
                case "BARCODE", "EAN" -> line.barcode = val;
                case "DESC", "DESCRIPTION", "NAME", "PRODUCT" -> {
                    line.productName = val;
                    line.productNameConfidence = 0.88d;
                }
                case "QTY", "QUANTITY" -> line.quantity = parseDouble(val);
                case "FREE", "FREEQTY" -> line.freeQuantity = parseDouble(val);
                case "COST", "UNITCOST", "PRICE", "RATE", "PURCHASERATE" -> line.purchaseRate = parseDouble(val);
                case "MRP" -> line.mrp = parseDouble(val);
                case "GST", "GSTPERCENT" -> line.gstPercent = parseDouble(val);
                case "DISC", "DISCOUNT" -> line.discount = parseDouble(val);
                case "TAXABLE" -> line.taxableAmount = parseDouble(val);
                case "HSN" -> line.hsn = val;
                case "UOM" -> line.uom = val;
                case "TOTAL" -> line.lineTotal = parseDouble(val);
                case "BATCH", "BATCHNUMBER" -> line.batchNumber = val;
                case "EXPIRY", "EXPIRYDATE" -> line.expiryDate = val;
                default -> { /* ignore unknown keys */ }
            }
        }
        if (line.productName == null || line.productName.isBlank()) {
            line.productName = line.supplierSku != null ? line.supplierSku : "Line " + lineNo;
            line.productNameConfidence = 0.45d;
        }
        if (line.quantity == null) {
            line.quantity = 1d;
        }
        if (line.productNameConfidence != null && line.productNameConfidence < 0.7d) {
            /* review flag applied by caller */
        }
        return line;
    }

    public static String preview(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.replaceAll("[\\r\\n]+", " ").trim();
        return trimmed.length() > 400 ? trimmed.substring(0, 400) : trimmed;
    }

    private static boolean startsWith(String line, String prefix) {
        return line.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    private static String valueAfter(String line, String prefix) {
        return line.substring(prefix.length()).trim();
    }

    private static Double parseDouble(String raw) {
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

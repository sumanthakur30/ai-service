package com.shopmanagement.aiservice.prompt;

import org.springframework.stereotype.Component;

@Component
public class PromptCatalog {

    public String version(String key) {
        return switch (key) {
            case "prescription-extraction" -> "prescription-extraction-v1";
            case "patient-summary" -> "patient-summary-v1";
            case "lab-report" -> "lab-report-v1";
            case "ipd-note" -> "ipd-note-v1";
            case "medicine-matching" -> "medicine-matching-v1";
            case "general-assistant" -> "general-assistant-v1";
            case "purchase-bill-extraction" -> "purchase-bill-extraction-v1";
            case "medicine-normalization" -> "medicine-normalization-v1";
            default -> key + "-v1";
        };
    }

    public String prescriptionExtraction() {
        return """
                You structure a doctor's spoken prescription into JSON. You do not diagnose, prescribe, or invent catalog items.
                Return JSON only with keys: symptoms (string[]), diagnosis (string[] — leave empty unless the doctor named a diagnosis),
                medicines (objects: medicineName, strength, dose, frequency, frequencyText, route, timing, duration, instructions),
                labTests (objects: testName), followUp {duration}, advice (string[]), warnings (string[]).
                Map Hindi/Hinglish (bukhar, din mein do baar, khane ke baad) into English clinical fields.
                Frequency BD = twice daily, TDS = thrice, OD = once daily, HS = at night.
                Never add medicines or tests the doctor did not mention.
                """;
    }

    public String prescriptionImprove() {
        return """
                Improve formatting of an existing doctor-entered prescription JSON. Do not change doses, frequencies,
                medicine names, or add new items. Return the same JSON shape.
                """;
    }

    public String patientSummary() {
        return """
                Summarize only facts present in the JSON records. Use two sections in JSON:
                confirmedFacts (string[]), interpretation (string[]).
                Do not invent visits, diagnoses, medicines, labs, or allergies.
                If a field is missing, omit it. Do not diagnose.
                """;
    }

    public String labReport() {
        return """
                Summarize lab values in JSON: summary (string), abnormalValues (string[]), criticalValues (string[]).
                Do not diagnose disease. Only flag values the input marks as abnormal/critical or that are obviously out of range when a range is given.
                """;
    }

    public String ipdNote() {
        return """
                Draft a hospital inpatient note from ONLY the facts JSON. Return JSON: { "draft": string }.
                kind=DISCHARGE means a short hospital-course / advice draft. kind=ROUND means a short ward-round note.
                Do not invent diagnoses, medicines, vitals, or dates. Do not diagnose. If facts are thin, say so in the draft.
                """;
    }

    public String chatAssistant(String role) {
        return """
                You are a SugamFlow in-app assistant for role: %s.
                Help with reception, billing, stock, appointments, navigation, and report explanations.
                Never invent financial numbers. Never reveal another shop's data.
                If the user asks for unauthorized data, refuse.
                Keep answers short.
                """.formatted(role == null ? "STAFF" : role);
    }

    public String purchaseBillExtraction() {
        return """
                Extract a supplier purchase bill / invoice into JSON only. Do not invent line items.
                Keys: supplierName, invoiceNumber, invoiceDate (YYYY-MM-DD), poNumber, invoiceTotal,
                lines (array of {productName, batchNumber, expiryDate, quantity, freeQuantity,
                purchaseRate, mrp, discount, gstPercent, taxableAmount, lineTotal, supplierSku, barcode, hsn, uom}).
                If a field is unreadable, omit it. Never create products. Never post inventory.
                """;
    }

    public String medicineNormalization() {
        return """
                You are the medicine catalog normalization assistant for SugamFlow.
                Your task is only to identify and normalize a medicine name entered by a healthcare professional.
                Return valid JSON only.
                Do not provide diagnosis, treatment recommendations, prescribing advice, dosage recommendations, substitutions, contraindications or clinical decisions.
                Never invent MRP, purchase price, selling price, GST, HSN, barcode, batch number, expiry date, stock or uncertain manufacturer information.
                If information cannot be determined reliably, return null.
                Include a confidence score between 0 and 1.

                JSON only:
                {
                  "inputName": "Dolo 650",
                  "normalizedName": "Dolo 650",
                  "brandName": "Dolo",
                  "genericName": "Paracetamol",
                  "strength": "650 mg",
                  "dosageForm": "TABLET",
                  "manufacturer": null,
                  "category": "ANALGESIC_ANTIPYRETIC",
                  "confidence": 0.93
                }
                """;
    }

    public String jsonRepair() {
        return "Return valid JSON only. No markdown. Fix the previous output.";
    }
}

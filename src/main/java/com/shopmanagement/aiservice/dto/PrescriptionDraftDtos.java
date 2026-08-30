package com.shopmanagement.aiservice.dto;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.shopmanagement.aiservice.exception.MedicalSafety;

public final class PrescriptionDraftDtos {

    private PrescriptionDraftDtos() {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ParseRequest {
        public String doctorId;
        public String patientId;
        public String shopId;
        public String text;
        public String language;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MedicineLine {
        public String medicineName;
        public String spokenMedicine;
        public String strength;
        public String dose;
        public String frequency;
        public String frequencyText;
        public String route;
        public String timing;
        public String duration;
        public String instructions;
        public List<CatalogMatch> matchedProducts = new ArrayList<>();
        public String matchStatus;
        public boolean requireManualSelection;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LabLine {
        public String testName;
        public String spokenTest;
        public List<CatalogMatch> matchedTests = new ArrayList<>();
        public String matchStatus;
        public boolean requireManualSelection;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CatalogMatch {
        public Long productId;
        public String testCode;
        public String name;
        public double confidence;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FollowUp {
        public String duration;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LlmDraft {
        public List<String> symptoms = new ArrayList<>();
        public List<String> diagnosis = new ArrayList<>();
        public List<MedicineLine> medicines = new ArrayList<>();
        public List<LabLine> labTests = new ArrayList<>();
        public FollowUp followUp = new FollowUp();
        public List<String> advice = new ArrayList<>();
        public List<String> warnings = new ArrayList<>();
    }

    public static class ParseResponse {
        public boolean draftOnly = true;
        public boolean autoSaved = false;
        public String disclaimer = MedicalSafety.DISCLAIMER;
        public List<String> symptoms = new ArrayList<>();
        public List<String> diagnosis = new ArrayList<>();
        public List<MedicineLine> medicines = new ArrayList<>();
        public List<LabLine> labTests = new ArrayList<>();
        public FollowUp followUp = new FollowUp();
        public List<String> advice = new ArrayList<>();
        public List<String> warnings = new ArrayList<>();
        public String promptVersion;
        public String provider;
        public String model;
    }

    public static class ValidateIssue {
        public String code;
        public String message;
        public String field;
    }

    public static class ValidateResponse {
        public boolean draftOnly = true;
        public String disclaimer = MedicalSafety.DISCLAIMER;
        public List<ValidateIssue> issues = new ArrayList<>();
    }
}

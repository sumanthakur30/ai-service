package com.shopmanagement.aiservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

public final class MedicineNormalizeDtos {

    private MedicineNormalizeDtos() {}

    public record NormalizeRequest(String inputName) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NormalizeResponse {
        public String inputName;
        public String normalizedName;
        public String brandName;
        public String genericName;
        public String strength;
        public String dosageForm;
        public String manufacturer;
        public String category;
        public Double confidence;
        public String model;
        public boolean cached;
    }
}

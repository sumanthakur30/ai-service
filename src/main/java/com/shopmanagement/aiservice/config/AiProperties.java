package com.shopmanagement.aiservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    private boolean enabled = true;
    private String provider = "OLLAMA";
    private String model = "qwen3:8b";
    private double temperature = 0.2;
    private int maxOutputTokens = 2048;
    private long timeoutMs = 45_000;
    private int maxConcurrent = 4;
    private boolean allowExternalProvider = false;
    private double matchConfidenceThreshold = 0.75;
    private Features features = new Features();
    private Limits limits = new Limits();
    private long maxDocumentBytes = 15_728_640L;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }
    public int getMaxOutputTokens() { return maxOutputTokens; }
    public void setMaxOutputTokens(int maxOutputTokens) { this.maxOutputTokens = maxOutputTokens; }
    public long getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(long timeoutMs) { this.timeoutMs = timeoutMs; }
    public int getMaxConcurrent() { return maxConcurrent; }
    public void setMaxConcurrent(int maxConcurrent) { this.maxConcurrent = maxConcurrent; }
    public boolean isAllowExternalProvider() { return allowExternalProvider; }
    public void setAllowExternalProvider(boolean allowExternalProvider) { this.allowExternalProvider = allowExternalProvider; }
    public double getMatchConfidenceThreshold() { return matchConfidenceThreshold; }
    public void setMatchConfidenceThreshold(double matchConfidenceThreshold) { this.matchConfidenceThreshold = matchConfidenceThreshold; }
    public Features getFeatures() { return features; }
    public void setFeatures(Features features) { this.features = features; }
    public Limits getLimits() { return limits; }
    public void setLimits(Limits limits) { this.limits = limits; }
    public long getMaxDocumentBytes() { return maxDocumentBytes; }
    public void setMaxDocumentBytes(long maxDocumentBytes) { this.maxDocumentBytes = maxDocumentBytes; }

    public static class Features {
        private boolean voicePrescription = true;
        private boolean patientSummary = true;
        private boolean labReport = true;
        private boolean chat = true;
        private boolean purchaseBillOcr = true;
        private boolean productMatching = true;

        public boolean isVoicePrescription() { return voicePrescription; }
        public void setVoicePrescription(boolean voicePrescription) { this.voicePrescription = voicePrescription; }
        public boolean isPatientSummary() { return patientSummary; }
        public void setPatientSummary(boolean patientSummary) { this.patientSummary = patientSummary; }
        public boolean isLabReport() { return labReport; }
        public void setLabReport(boolean labReport) { this.labReport = labReport; }
        public boolean isChat() { return chat; }
        public void setChat(boolean chat) { this.chat = chat; }
        public boolean isPurchaseBillOcr() { return purchaseBillOcr; }
        public void setPurchaseBillOcr(boolean purchaseBillOcr) { this.purchaseBillOcr = purchaseBillOcr; }
        public boolean isProductMatching() { return productMatching; }
        public void setProductMatching(boolean productMatching) { this.productMatching = productMatching; }
    }

    /** Super Admin / ops configure these; plans are not hard-coded here. */
    public static class Limits {
        private long purchaseBillOcrMonthly = 100;
        private long purchaseBillOcrDaily = 0;

        public long getPurchaseBillOcrMonthly() { return purchaseBillOcrMonthly; }
        public void setPurchaseBillOcrMonthly(long purchaseBillOcrMonthly) {
            this.purchaseBillOcrMonthly = purchaseBillOcrMonthly;
        }
        public long getPurchaseBillOcrDaily() { return purchaseBillOcrDaily; }
        public void setPurchaseBillOcrDaily(long purchaseBillOcrDaily) { this.purchaseBillOcrDaily = purchaseBillOcrDaily; }
    }
}

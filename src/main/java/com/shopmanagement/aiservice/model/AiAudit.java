package com.shopmanagement.aiservice.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ai_audit")
public class AiAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "shop_id")
    private String shopId;
    @Column(name = "branch_id")
    private Long branchId;
    @Column(name = "user_id")
    private String userId;
    private String role;
    private String feature;
    private String provider;
    private String model;
    @Column(name = "prompt_version")
    private String promptVersion;
    @Column(name = "request_timestamp")
    private Instant requestTimestamp;
    @Column(name = "response_timestamp")
    private Instant responseTimestamp;
    @Column(name = "duration_ms")
    private Long durationMs;
    private String status;
    @Column(name = "error_code")
    private String errorCode;
    @Column(name = "token_usage")
    private Integer tokenUsage;
    @Column(name = "request_hash")
    private String requestHash;

    public Long getId() { return id; }
    public void setShopId(String shopId) { this.shopId = shopId; }
    public void setBranchId(Long branchId) { this.branchId = branchId; }
    public void setUserId(String userId) { this.userId = userId; }
    public void setRole(String role) { this.role = role; }
    public void setFeature(String feature) { this.feature = feature; }
    public void setProvider(String provider) { this.provider = provider; }
    public void setModel(String model) { this.model = model; }
    public void setPromptVersion(String promptVersion) { this.promptVersion = promptVersion; }
    public void setRequestTimestamp(Instant requestTimestamp) { this.requestTimestamp = requestTimestamp; }
    public void setResponseTimestamp(Instant responseTimestamp) { this.responseTimestamp = responseTimestamp; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
    public void setStatus(String status) { this.status = status; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public void setTokenUsage(Integer tokenUsage) { this.tokenUsage = tokenUsage; }
    public void setRequestHash(String requestHash) { this.requestHash = requestHash; }
}

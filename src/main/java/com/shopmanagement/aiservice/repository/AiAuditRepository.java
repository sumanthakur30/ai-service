package com.shopmanagement.aiservice.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shopmanagement.aiservice.model.AiAudit;

public interface AiAuditRepository extends JpaRepository<AiAudit, Long> {

    long countByShopIdAndFeatureAndStatusAndRequestTimestampGreaterThanEqual(
            String shopId, String feature, String status, Instant from);
}

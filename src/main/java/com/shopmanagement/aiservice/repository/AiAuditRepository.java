package com.shopmanagement.aiservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shopmanagement.aiservice.model.AiAudit;

public interface AiAuditRepository extends JpaRepository<AiAudit, Long> {
}

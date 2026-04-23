package com.gigha.nomina.infrastructure.adapter.out.persistence;

import com.gigha.nomina.domain.model.RejectedOvertimeEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RejectedOvertimeEntryJpaRepository extends JpaRepository<RejectedOvertimeEntry, Long> {
    List<RejectedOvertimeEntry> findByTenantId(String tenantId);
    long countByTenantId(String tenantId);
}
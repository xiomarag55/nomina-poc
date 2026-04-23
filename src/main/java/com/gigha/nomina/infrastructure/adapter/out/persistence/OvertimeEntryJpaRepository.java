package com.gigha.nomina.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OvertimeEntryJpaRepository extends JpaRepository<OvertimeEntryEntity, Long> {
    List<OvertimeEntryEntity> findByTenantId(String tenantId);
    long countByTenantId(String tenantId);
}
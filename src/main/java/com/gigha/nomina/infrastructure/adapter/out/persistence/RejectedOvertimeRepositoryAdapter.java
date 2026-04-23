package com.gigha.nomina.infrastructure.adapter.out.persistence;

import com.gigha.nomina.domain.model.RejectedOvertimeEntry;
import com.gigha.nomina.domain.port.RejectedOvertimeRepository;
import com.gigha.nomina.infrastructure.multitenancy.TenantContext;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RejectedOvertimeRepositoryAdapter implements RejectedOvertimeRepository {

    private final RejectedOvertimeEntryJpaRepository jpaRepository;

    public RejectedOvertimeRepositoryAdapter(RejectedOvertimeEntryJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void saveAll(List<RejectedOvertimeEntry> entries) {
        jpaRepository.saveAll(entries);
    }

    @Override
    public List<RejectedOvertimeEntry> findAll() {
        return jpaRepository.findByTenantId(TenantContext.get());
    }

    @Override
    public long count() {
        return jpaRepository.countByTenantId(TenantContext.get());
    }
}

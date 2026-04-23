package com.gigha.nomina.infrastructure.adapter.out.persistence;

import com.gigha.nomina.domain.model.OvertimeEntry;
import com.gigha.nomina.domain.model.OvertimeType;
import com.gigha.nomina.domain.port.OvertimeRepository;
import com.gigha.nomina.infrastructure.multitenancy.TenantContext;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OvertimeRepositoryAdapter implements OvertimeRepository {

    private final OvertimeEntryJpaRepository jpaRepository;

    public OvertimeRepositoryAdapter(OvertimeEntryJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void saveAll(List<OvertimeEntry> entries) {
        List<OvertimeEntryEntity> entities = entries.stream()
                .map(this::toEntity)
                .toList();
        jpaRepository.saveAll(entities);
    }

    @Override
    public List<OvertimeEntry> findAll() {
        return jpaRepository.findByTenantId(TenantContext.get()).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public long count() {
        return jpaRepository.countByTenantId(TenantContext.get());
    }

    private OvertimeEntryEntity toEntity(OvertimeEntry domain) {
        OvertimeEntryEntity entity = new OvertimeEntryEntity();
        entity.setTenantId(domain.getTenantId());
        entity.setEmployeeDoc(domain.getEmployeeDoc());
        entity.setOvertimeType(domain.getOvertimeType().name());
        entity.setHoursAmount(domain.getHoursAmount());
        entity.setReportDate(domain.getReportDate());
        entity.setValidationStatus("SUCCESS");
        return entity;
    }

    private OvertimeEntry toDomain(OvertimeEntryEntity entity) {
        return new OvertimeEntry(
                entity.getEmployeeDoc(),
                OvertimeType.valueOf(entity.getOvertimeType()),
                entity.getHoursAmount(),
                entity.getReportDate(),
                entity.getTenantId()
        );
    }
}

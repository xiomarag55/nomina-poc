package com.gigha.nomina.domain.port;

import java.time.LocalDate;

/**
 * Contrato base para cualquier tipo de novedad de nómina.
 * Implementaciones: OvertimeEntry, DisabilityEntry, BonusEntry, etc.
 */
public interface NoveltyEntry {
    String getEmployeeDoc();
    LocalDate getReportDate();
    String getTenantId();
    String noveltyType();
}

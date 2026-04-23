package com.gigha.nomina.domain.model;

import com.gigha.nomina.domain.port.NoveltyEntry;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDate;

@AllArgsConstructor
@Data
public class DisabilityEntry implements NoveltyEntry {

    private final String employeeDoc;
    private final DisabilityType disabilityType;
    private final int days;
    private final LocalDate startDate;
    private final String tenantId;

    @Override
    public LocalDate getReportDate() {
        return startDate;
    }

    @Override
    public String noveltyType() {
        return "DISABILITY";
    }
}

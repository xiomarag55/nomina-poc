package com.gigha.nomina.domain.model;

import com.gigha.nomina.domain.port.NoveltyEntry;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@AllArgsConstructor
@Data
public class OvertimeEntry implements NoveltyEntry {

    private final String employeeDoc;
    private final OvertimeType overtimeType;
    private final BigDecimal hoursAmount;
    private final LocalDate reportDate;
    private final String tenantId;

    @Override
    public String noveltyType() {
        return "OVERTIME";
    }
}

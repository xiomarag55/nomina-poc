package com.gigha.nomina.infrastructure.batch;

import com.gigha.nomina.domain.model.OvertimeCsvRow;
import com.gigha.nomina.domain.model.OvertimeEntry;
import com.gigha.nomina.domain.model.OvertimeType;
import com.gigha.nomina.domain.model.RejectedOvertimeEntry;
import com.gigha.nomina.domain.model.ValidationResult;
import com.gigha.nomina.domain.port.ErrorLogPort;
import com.gigha.nomina.domain.port.OvertimeValidationService;
import com.gigha.nomina.infrastructure.multitenancy.TenantContext;
import org.springframework.batch.item.ItemProcessor;

import java.math.BigDecimal;
import java.time.LocalDate;

public class OvertimeBatchItemProcessor implements ItemProcessor<OvertimeCsvRow, ProcessedEntry> {

    private final OvertimeValidationService validationService;
    private final ErrorLogPort errorLogPort;

    public OvertimeBatchItemProcessor(OvertimeValidationService validationService,
                                      ErrorLogPort errorLogPort) {
        this.validationService = validationService;
        this.errorLogPort = errorLogPort;
    }

    @Override
    public ProcessedEntry process(OvertimeCsvRow row) {
        String tenantId = TenantContext.get();
        ValidationResult result = validationService.validate(
                row.getEmployeeDoc(), row.getOvertimeType(), row.getHoursAmount(), row.getReportDate());

        if (result.isValid()) {
            OvertimeEntry entry = new OvertimeEntry(
                    row.getEmployeeDoc().trim(),
                    OvertimeType.valueOf(row.getOvertimeType().trim().toUpperCase()),
                    new BigDecimal(row.getHoursAmount().trim().replace(",", ".")),
                    LocalDate.parse(row.getReportDate().trim()),
                    tenantId
            );
            return new ProcessedEntry.Valid(entry);
        } else {
            errorLogPort.log(row, result.getErrors());
            RejectedOvertimeEntry rejected = new RejectedOvertimeEntry(
                    tenantId,
                    row.getEmployeeDoc(),
                    row.getOvertimeType(),
                    row.getHoursAmount(),
                    row.getReportDate(),
                    result.getErrorSummary()
            );
            return new ProcessedEntry.Rejected(rejected);
        }
    }
}

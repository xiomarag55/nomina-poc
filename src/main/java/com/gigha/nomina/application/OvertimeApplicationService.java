package com.gigha.nomina.application;

import com.gigha.nomina.application.dto.OvertimeProcessResponse;
import com.gigha.nomina.application.dto.ServiceStatusResponse;
import com.gigha.nomina.domain.model.OvertimeCsvRow;
import com.gigha.nomina.domain.model.OvertimeEntry;
import com.gigha.nomina.domain.model.OvertimeType;
import com.gigha.nomina.domain.model.RejectedOvertimeEntry;
import com.gigha.nomina.domain.model.ValidationResult;
import com.gigha.nomina.domain.port.ErrorLogPort;
import com.gigha.nomina.domain.port.OvertimeRepository;
import com.gigha.nomina.domain.port.OvertimeValidationService;
import com.gigha.nomina.domain.port.RejectedOvertimeRepository;
import com.gigha.nomina.infrastructure.multitenancy.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class OvertimeApplicationService {

    private final OvertimeValidationService validationService;
    private final OvertimeRepository overtimeRepository;
    private final RejectedOvertimeRepository rejectedRepository;
    private final ErrorLogPort errorLogPort;

    public OvertimeApplicationService(OvertimeValidationService validationService,
                                      OvertimeRepository overtimeRepository,
                                      RejectedOvertimeRepository rejectedRepository,
                                      ErrorLogPort errorLogPort) {
        this.validationService = validationService;
        this.overtimeRepository = overtimeRepository;
        this.rejectedRepository = rejectedRepository;
        this.errorLogPort = errorLogPort;
    }

    public OvertimeProcessResponse processFile(MultipartFile file) throws IOException {
        String tenantId = TenantContext.get();
        List<OvertimeCsvRow> rows = parseCsv(file);
        List<OvertimeEntry> validEntries = new ArrayList<>();
        List<RejectedOvertimeEntry> rejectedEntries = new ArrayList<>();

        for (OvertimeCsvRow row : rows) {
            ValidationResult result = validationService.validate(
                    row.getEmployeeDoc(), row.getOvertimeType(), row.getHoursAmount(), row.getReportDate());

            if (result.isValid()) {
                validEntries.add(toOvertimeEntry(row, tenantId));
            } else {
                rejectedEntries.add(toRejectedEntry(row, result.getErrorSummary(), tenantId));
                errorLogPort.log(row, result.getErrors());
            }
        }

        overtimeRepository.saveAll(validEntries);
        rejectedRepository.saveAll(rejectedEntries);

        return OvertimeProcessResponse.completed(rows.size(), validEntries.size(), rejectedEntries.size());
    }

    public List<OvertimeEntry> findAllValid() {
        return overtimeRepository.findAll();
    }

    public List<RejectedOvertimeEntry> findAllRejected() {
        return rejectedRepository.findAll();
    }

    public ServiceStatusResponse getStatus() {
        return new ServiceStatusResponse("nomina", "active",
                overtimeRepository.count(), rejectedRepository.count());
    }

    private List<OvertimeCsvRow> parseCsv(MultipartFile file) throws IOException {
        List<OvertimeCsvRow> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            reader.readLine(); // skip header
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length >= 4) {
                    rows.add(new OvertimeCsvRow(parts[0], parts[1], parts[2], parts[3]));
                }
            }
        }
        return rows;
    }

    private OvertimeEntry toOvertimeEntry(OvertimeCsvRow row, String tenantId) {
        return new OvertimeEntry(
                row.getEmployeeDoc().trim(),
                OvertimeType.valueOf(row.getOvertimeType().trim().toUpperCase()),
                new BigDecimal(row.getHoursAmount().trim().replace(",", ".")),
                LocalDate.parse(row.getReportDate().trim()),
                tenantId
        );
    }

    private RejectedOvertimeEntry toRejectedEntry(OvertimeCsvRow row, String errorSummary, String tenantId) {
        return new RejectedOvertimeEntry(
                tenantId,
                row.getEmployeeDoc(),
                row.getOvertimeType(),
                row.getHoursAmount(),
                row.getReportDate(),
                errorSummary
        );
    }
}

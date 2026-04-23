package com.gigha.nomina.infrastructure.adapter.out.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "overtime_entries")
public class OvertimeEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "overtime_id")
    private Long overtimeId;

    @Column(name = "tenant_id", nullable = false, length = 100)
    private String tenantId;

    @Column(name = "employee_doc", nullable = false, length = 20)
    private String employeeDoc;

    @Column(name = "overtime_type", nullable = false, length = 50)
    private String overtimeType;

    @Column(name = "hours_amount", nullable = false, precision = 5, scale = 2)
    private BigDecimal hoursAmount;

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "validation_status", length = 20)
    private String validationStatus;

    @PrePersist
    void onPersist() {
        this.processedAt = LocalDateTime.now();
        if (this.validationStatus == null) this.validationStatus = "SUCCESS";
    }

    public Long getOvertimeId() { return overtimeId; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getEmployeeDoc() { return employeeDoc; }
    public void setEmployeeDoc(String employeeDoc) { this.employeeDoc = employeeDoc; }
    public String getOvertimeType() { return overtimeType; }
    public void setOvertimeType(String overtimeType) { this.overtimeType = overtimeType; }
    public BigDecimal getHoursAmount() { return hoursAmount; }
    public void setHoursAmount(BigDecimal hoursAmount) { this.hoursAmount = hoursAmount; }
    public LocalDate getReportDate() { return reportDate; }
    public void setReportDate(LocalDate reportDate) { this.reportDate = reportDate; }
    public LocalDateTime getProcessedAt() { return processedAt; }
    public String getValidationStatus() { return validationStatus; }
    public void setValidationStatus(String validationStatus) { this.validationStatus = validationStatus; }
}

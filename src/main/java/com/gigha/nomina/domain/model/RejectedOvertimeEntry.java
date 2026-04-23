package com.gigha.nomina.domain.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "rejected_entries")
public class RejectedOvertimeEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rejected_id")
    private Long rejectedId;

    @Column(name = "tenant_id", nullable = false, length = 100)
    private String tenantId;

    @Column(name = "employee_doc", length = 20)
    private String employeeDoc;

    @Column(name = "overtime_type", length = 50)
    private String overtimeType;

    @Column(name = "hours_amount", length = 20)
    private String hoursAmount;

    @Column(name = "report_date", length = 20)
    private String reportDate;

    @Column(name = "errors", length = 500)
    private String errors;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @PrePersist
    void onPersist() {
        this.processedAt = LocalDateTime.now();
    }

    public RejectedOvertimeEntry() {}

    public RejectedOvertimeEntry(String tenantId, String employeeDoc, String overtimeType,
                                  String hoursAmount, String reportDate, String errors) {
        this.tenantId = tenantId;
        this.employeeDoc = employeeDoc;
        this.overtimeType = overtimeType;
        this.hoursAmount = hoursAmount;
        this.reportDate = reportDate;
        this.errors = errors;
    }

}

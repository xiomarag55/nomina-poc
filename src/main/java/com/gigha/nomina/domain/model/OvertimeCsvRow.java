package com.gigha.nomina.domain.model;

import lombok.Getter;

@Getter
public class OvertimeCsvRow {

    private String employeeDoc;
    private String overtimeType;
    private String hoursAmount;
    private String reportDate;

    public OvertimeCsvRow() {}

    public OvertimeCsvRow(String employeeDoc, String overtimeType, String hoursAmount, String reportDate) {
        this.employeeDoc = employeeDoc;
        this.overtimeType = overtimeType;
        this.hoursAmount = hoursAmount;
        this.reportDate = reportDate;
    }

}
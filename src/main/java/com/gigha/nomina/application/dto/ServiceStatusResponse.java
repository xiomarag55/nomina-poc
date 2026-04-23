package com.gigha.nomina.application.dto;

public record ServiceStatusResponse(
        String service,
        String status,
        long validRecords,
        long rejectedRecords
) {}

package com.gigha.nomina.application.dto;

public record OvertimeProcessResponse(
        String status,
        int processedCount,
        int validCount,
        int invalidCount
) {
    public static OvertimeProcessResponse completed(int total, int valid, int invalid) {
        return new OvertimeProcessResponse("COMPLETED", total, valid, invalid);
    }
}

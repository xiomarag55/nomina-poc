package com.gigha.nomina.domain.port;

import com.gigha.nomina.domain.model.OvertimeCsvRow;

import java.util.List;

public interface ErrorLogPort {
    void log(OvertimeCsvRow row, List<String> errors);
}
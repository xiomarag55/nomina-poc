package com.gigha.nomina.domain.port;

import com.gigha.nomina.domain.model.OvertimeEntry;

import java.util.List;

public interface OvertimeRepository {
    void saveAll(List<OvertimeEntry> entries);
    List<OvertimeEntry> findAll();
    long count();
}
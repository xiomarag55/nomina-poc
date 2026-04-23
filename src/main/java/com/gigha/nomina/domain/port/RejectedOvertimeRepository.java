package com.gigha.nomina.domain.port;

import com.gigha.nomina.domain.model.RejectedOvertimeEntry;

import java.util.List;

public interface RejectedOvertimeRepository {
    void saveAll(List<RejectedOvertimeEntry> entries);
    List<RejectedOvertimeEntry> findAll();
    long count();
}

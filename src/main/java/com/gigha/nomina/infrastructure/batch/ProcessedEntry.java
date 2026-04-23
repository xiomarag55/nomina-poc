package com.gigha.nomina.infrastructure.batch;

import com.gigha.nomina.domain.model.OvertimeEntry;
import com.gigha.nomina.domain.model.RejectedOvertimeEntry;

/**
 * Resultado del ItemProcessor: válido o rechazado.
 * El ItemWriter enruta cada caso al repositorio correspondiente.
 */
public sealed interface ProcessedEntry permits ProcessedEntry.Valid, ProcessedEntry.Rejected {

    record Valid(OvertimeEntry entry) implements ProcessedEntry {}

    record Rejected(RejectedOvertimeEntry entry) implements ProcessedEntry {}
}
